/*
 * Copyright © 2013 Sven Ruppert (contact@sven-ruppert.com)
 *
 * Licensed under the EUPL, Version 1.2 (the "Licence");
 * you may not use this file except in compliance with the Licence.
 * You may obtain a copy of the Licence at:
 *
 *     https://joinup.ec.europa.eu/software/page/eupl
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the Licence is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the Licence for the specific language governing permissions and
 * limitations under the Licence.
 */

package com.skadisquad.my;

import com.skadisquad.my.i18n.AppI18NProvider;
import com.svenruppert.dependencies.core.logger.HasLogger;
import com.svenruppert.functional.result.Result;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import org.eclipse.jetty.ee11.servlet.ServletHolder;
import org.eclipse.jetty.ee11.webapp.MetaInfConfiguration;
import org.eclipse.jetty.ee11.webapp.WebAppContext;
import org.eclipse.jetty.server.ForwardedRequestCustomizer;
import org.eclipse.jetty.server.HttpConfiguration;
import org.eclipse.jetty.server.HttpConnectionFactory;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.server.ServerConnector;
import org.eclipse.jetty.util.resource.Resource;
import org.eclipse.jetty.util.resource.ResourceFactory;

/**
 * Embedded-Jetty launcher of the fat jar ({@code _shadejar} profile):
 * {@code java -jar target/application.jar}.
 *
 * <p>Configuration — each value from a system property or, if that is
 * not set, from an environment variable:
 *
 * <table>
 *   <caption>Launcher settings</caption>
 *   <tr><th>Property</th><th>Environment</th><th>Default</th><th>Meaning</th></tr>
 *   <tr><td>{@code app.host}</td><td>{@code APP_HOST}</td><td>{@code 127.0.0.1}</td>
 *       <td>bind address</td></tr>
 *   <tr><td>{@code app.port}</td><td>{@code APP_PORT}</td><td>{@code 8080}</td>
 *       <td>HTTP port</td></tr>
 *   <tr><td>{@code app.forwarded}</td><td>{@code APP_FORWARDED}</td><td>{@code false}</td>
 *       <td>trust {@code Forwarded} / {@code X-Forwarded-*} headers of a reverse proxy
 *       (client address, scheme; the session cookie then gets {@code Secure} behind
 *       HTTPS)</td></tr>
 *   <tr><td>{@code app.storage.dir}</td><td>{@code APP_STORAGE_DIR}</td><td>{@code ./data}</td>
 *       <td>data directory (see {@code AppStoragePaths})</td></tr>
 *   <tr><td>{@code vaadin.contentSecurityPolicy}</td><td>{@code APP_CONTENT_SECURITY_POLICY}</td>
 *       <td>{@code warn}</td>
 *       <td>Vaadin's strict, nonce-based CSP: {@code warn} sends it report-only and logs
 *       violating calls, {@code strict} enforces it, {@code off} sends none</td></tr>
 *   <tr><td>{@code app.trial.banner}</td><td>{@code APP_TRIAL_BANNER}</td><td>{@code true}</td>
 *       <td>show the trial-operation notice (see {@code TrialBanner})</td></tr>
 * </table>
 *
 * <p>The Vaadin servlet is the app's own {@link AppServlet} with the same
 * init parameters {@code WEB-INF/web.xml} gives it in WAR mode (production
 * mode, custom {@code I18NProvider}, CSP mode). Routes are found by Jetty's annotation
 * scan of the jar.
 */
public final class Application implements HasLogger {

  public static final String DEFAULT_HOST = "127.0.0.1";
  public static final int DEFAULT_PORT = 8080;
  /** Report-only until the app has been checked under the enforced policy. */
  public static final String DEFAULT_CONTENT_SECURITY_POLICY = "warn";
  static final String CSP_INIT_PARAMETER = "contentSecurityPolicy";
  /**
   * Container classpath entries Jetty scans for routes and initializers: every jar (the fat jar)
   * and a {@code classes} directory, which is where the routes are when the server is started
   * from a build tree, as in the tests.
   */
  static final String CONTAINER_SCAN_PATTERN = ".*\\.jar$|.*/classes/?$";

  private Application() {
  }

  public static void main(String[] args) {
    new Application().launch();
  }

  private void launch() {
    String host = resolve("app.host", "APP_HOST", DEFAULT_HOST);
    int port = resolvePort(DEFAULT_PORT);
    boolean forwarded = Boolean.parseBoolean(resolve("app.forwarded", "APP_FORWARDED", "false"));
    startServer(host, port, forwarded)
        .peek(server -> joinAndShutdown(server, host, port))
        .peekFailure(cause -> abortOnStartupFailure(host, port, cause));
  }

  /** Builds and starts the server; the result carries the running server or the cause. */
  public static Result<Server, Exception> startServer(String host, int port, boolean forwarded) {
    ClassLoader loader = Application.class.getClassLoader();
    if (loader.getResource("META-INF/VAADIN/webapp/index.html") == null) {
      return Result.failure(new IllegalStateException(
          "Vaadin frontend bundle not on the classpath (META-INF/VAADIN/webapp/index.html) — "
              + "build with ./mvnw -P production,_shadejar package"));
    }
    try {
      Server server = new Server();
      HttpConfiguration httpConfig = new HttpConfiguration();
      httpConfig.setSendServerVersion(false);
      if (forwarded) {
        httpConfig.addCustomizer(new ForwardedRequestCustomizer());
      }
      ServerConnector connector = new ServerConnector(server, new HttpConnectionFactory(httpConfig));
      connector.setHost(host);
      connector.setPort(port);
      server.addConnector(connector);

      WebAppContext webapp = new WebAppContext();
      webapp.setContextPath("/");
      ResourceFactory resources = ResourceFactory.of(webapp);
      Resource base = resources.newClassLoaderResource("META-INF/resources", true);
      if (base == null) {
        base = resources.newMemoryResource(Application.class.getResource("/"));
      }
      webapp.setBaseResource(base);
      webapp.setAttribute(MetaInfConfiguration.CONTAINER_JAR_PATTERN, CONTAINER_SCAN_PATTERN);
      webapp.setAttribute(MetaInfConfiguration.WEBINF_JAR_PATTERN, ".*\\.jar$");
      webapp.setParentLoaderPriority(true);

      webapp.getSessionHandler().getSessionCookieConfig()
          .setName(SessionCookieConfigurer.SESSION_COOKIE_NAME);
      webapp.getSessionHandler().getSessionCookieConfig().setHttpOnly(true);

      ServletHolder holder = new ServletHolder("Vaadin Servlet", AppServlet.class);
      holder.setInitOrder(1);
      holder.setAsyncSupported(true);
      holder.setInitParameter("productionMode", "true");
      holder.setInitParameter("i18n.provider", AppI18NProvider.class.getName());
      // Vaadin itself lets -Dvaadin.contentSecurityPolicy override this init parameter.
      holder.setInitParameter(CSP_INIT_PARAMETER, resolve("vaadin." + CSP_INIT_PARAMETER,
          "APP_CONTENT_SECURITY_POLICY", DEFAULT_CONTENT_SECURITY_POLICY));
      webapp.addServlet(holder, "/*");

      server.setHandler(webapp);
      server.start();
      return Result.success(server);
    } catch (Exception e) {
      return Result.failure(e);
    }
  }

  @SuppressFBWarnings(value = "DM_EXIT",
      justification = "intentional — main-class launcher exits non-zero so a process supervisor sees the failure")
  private void abortOnStartupFailure(String host, int port, Exception cause) {
    logger().error("Failed to start embedded Jetty on {}:{}", host, port, cause);
    System.exit(1);
  }

  private void joinAndShutdown(Server server, String host, int port) {
    Runtime.getRuntime().addShutdownHook(new Thread(() -> {
      try {
        server.stop();
        logger().info("Embedded Jetty stopped");
      } catch (Exception e) {
        logger().warn("Error during Jetty shutdown", e);
      }
    }, "embedded-jetty-shutdown"));
    logger().info("Embedded Jetty serving http://{}:{}/", host, port);
    try {
      server.join();
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      logger().warn("Server thread interrupted while joining", e);
    }
  }

  private static String resolve(String systemProperty, String envVariable, String fallback) {
    String fromSystem = System.getProperty(systemProperty);
    if (fromSystem != null && !fromSystem.isBlank()) return fromSystem;
    String fromEnv = System.getenv(envVariable);
    if (fromEnv != null && !fromEnv.isBlank()) return fromEnv;
    return fallback;
  }

  private static int resolvePort(int fallback) {
    String raw = resolve("app.port", "APP_PORT", Integer.toString(fallback));
    try {
      return Integer.parseInt(raw.strip());
    } catch (NumberFormatException ignored) {
      return fallback;
    }
  }
}
