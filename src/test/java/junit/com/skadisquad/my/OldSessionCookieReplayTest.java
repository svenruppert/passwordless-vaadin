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
package junit.com.skadisquad.my;

import com.skadisquad.my.Application;
import com.skadisquad.my.SessionCookieConfigurer;
import com.skadisquad.my.security.model.AppUser;
import com.skadisquad.my.security.model.UserDirectoryProvider;
import com.skadisquad.my.security.roles.AuthorizationRole;
import com.skadisquad.my.views.MainLayout;
import com.skadisquad.my.views.MyApplicationView;
import eu.jsentinel.jcustos.authorization.LoginView;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.server.ServerConnector;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The old session cookie after a sign-out, replayed against the real server: the embedded
 * Jetty of {@link Application}, spoken to over HTTP the way the browser speaks to it (Vaadin's
 * init and UIDL requests). Browserless tests see the invalidated session object; this test
 * sends the cookie value itself again and checks that it opens nothing.
 */
@DisplayName("Old session cookie after sign-out — replayed against the embedded Jetty")
class OldSessionCookieReplayTest {

  private static final String USERNAME = "replay@example.org";
  private static final String PASSWORD = "Nordlicht-2027-Basislager";
  private static final AppUser APPLICANT =
      new AppUser(4711L, "Replay", EnumSet.of(AuthorizationRole.APPLICANT));

  private static Server server;
  private static String base;

  @BeforeAll
  static void startServer() throws Exception {
    TestSupport.seedAdminAndResetBootstrap();
    TestSupport.freshApplications();
    UserDirectoryProvider.directory().addUser(USERNAME, PASSWORD, APPLICANT);
    server = Application.startServer("127.0.0.1", 0, false).getOrThrow();
    base = "http://127.0.0.1:" + ((ServerConnector) server.getConnectors()[0]).getLocalPort();
  }

  @AfterAll
  static void stopServer() throws Exception {
    if (server != null) {
      server.stop();
    }
  }

  @Test
  @DisplayName("the cookie of a signed-out session opens the login, not the account")
  void oldCookieAfterSignOutLeadsToLogin() throws Exception {
    UidlClient browser = new UidlClient(null);
    browser.init();
    browser.navigate("login");
    browser.setValue(LoginView.TF_USERNAME_ID, USERNAME);
    browser.setValue(LoginView.PF_PASSWORD_ID, PASSWORD);
    browser.click(LoginView.BTN_LOGIN_ID);
    String signedInCookie = browser.cookie;

    // control: while signed in, the same cookie opens the account in a new tab
    UidlClient sameCookie = new UidlClient(signedInCookie);
    sameCookie.init();
    String account = sameCookie.navigate(MyApplicationView.NAV);
    assertTrue(account.contains("\"" + MainLayout.ID_SIGN_OUT + "\""), "signed in before");
    assertFalse(account.contains(LoginView.TF_USERNAME_ID));

    browser.click(MainLayout.ID_SIGN_OUT);

    UidlClient replay = new UidlClient(signedInCookie);
    replay.init();
    assertNotEquals(signedInCookie, replay.cookie,
        "the server does not take up the old session again, it starts a new one");
    String page = replay.navigate(MyApplicationView.NAV);
    assertTrue(page.contains(LoginView.TF_USERNAME_ID), "the old cookie leads to the login");
    assertFalse(page.contains("\"" + MainLayout.ID_SIGN_OUT + "\""));
  }

  /** A minimal Vaadin client: init request, UIDL events, the session cookie. */
  private static final class UidlClient {

    private static final Pattern SECURITY_KEY =
        Pattern.compile("\"Vaadin-Security-Key\":\"([^\"]+)\"");
    private static final Pattern SYNC_ID = Pattern.compile("\"syncId\":(\\d+)");
    private static final Pattern UI_ID = Pattern.compile("\"v-uiId\":(\\d+)");
    private static final Pattern CLIENT_ID = Pattern.compile("\"clientId\":(\\d+)");
    private static final Pattern ELEMENT_ID = Pattern.compile(
        "\\{\"node\":(\\d+),\"type\":\"put\",\"key\":\"id\",\"feat\":\\d+,\"value\":\"([^\"]+)\"\\}");
    private static final Pattern SESSION_COOKIE =
        Pattern.compile(SessionCookieConfigurer.SESSION_COOKIE_NAME + "=([^;]+)");

    private final HttpClient http = HttpClient.newHttpClient();
    private final Map<String, Integer> nodes = new HashMap<>();
    private String cookie;
    private String securityKey;
    private String uiId;
    private int syncId;
    private int clientId;

    UidlClient(String cookie) {
      this.cookie = cookie;
    }

    void init() throws IOException, InterruptedException {
      String body = send(request("/?v-r=init&location=&query=").GET());
      securityKey = group(SECURITY_KEY, body);
      uiId = group(UI_ID, body);
      syncId = Integer.parseInt(group(SYNC_ID, body));
      clientId = 0;
    }

    String navigate(String route) throws IOException, InterruptedException {
      return rpc("{\"type\":\"event\",\"node\":1,\"event\":\"ui-navigate\",\"data\":{\"route\":\""
          + route + "\",\"query\":\"\",\"appShellTitle\":\"\",\"historyState\":{\"idx\":0},"
          + "\"trigger\":\"\"}}");
    }

    void setValue(String elementId, String value) throws IOException, InterruptedException {
      int node = node(elementId);
      rpc("{\"type\":\"mSync\",\"node\":" + node + ",\"feature\":1,\"property\":\"value\","
          + "\"value\":\"" + value + "\"},{\"type\":\"event\",\"node\":" + node
          + ",\"event\":\"change\"}");
    }

    void click(String elementId) throws IOException, InterruptedException {
      rpc("{\"type\":\"event\",\"node\":" + node(elementId) + ",\"event\":\"click\",\"data\":{"
          + "\"event.screenX\":0,\"event.screenY\":0,\"event.clientX\":0,\"event.clientY\":0,"
          + "\"event.detail\":1,\"event.button\":0,\"event.ctrlKey\":false,"
          + "\"event.shiftKey\":false,\"event.altKey\":false,\"event.metaKey\":false}}");
    }

    private String rpc(String calls) throws IOException, InterruptedException {
      String payload = "{\"csrfToken\":\"" + securityKey + "\",\"rpc\":[" + calls + "],"
          + "\"syncId\":" + syncId + ",\"clientId\":" + clientId + "}";
      String body = send(request("/?v-r=uidl&v-uiId=" + uiId)
          .header("Content-Type", "application/json; charset=UTF-8")
          .POST(HttpRequest.BodyPublishers.ofString(payload)));
      Matcher sync = SYNC_ID.matcher(body);
      if (sync.find()) {
        syncId = Integer.parseInt(sync.group(1));
      }
      Matcher client = CLIENT_ID.matcher(body);
      clientId = client.find() ? Integer.parseInt(client.group(1)) : clientId + 1;
      return body;
    }

    private HttpRequest.Builder request(String path) {
      HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(base + path));
      if (cookie != null) {
        builder.header("Cookie", SessionCookieConfigurer.SESSION_COOKIE_NAME + "=" + cookie);
      }
      return builder;
    }

    private String send(HttpRequest.Builder builder) throws IOException, InterruptedException {
      HttpResponse<String> response =
          http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
      response.headers().allValues("Set-Cookie").stream()
          .map(SESSION_COOKIE::matcher)
          .filter(Matcher::find)
          .forEach(matcher -> cookie = matcher.group(1));
      Matcher ids = ELEMENT_ID.matcher(response.body());
      while (ids.find()) {
        nodes.put(ids.group(2), Integer.parseInt(ids.group(1)));
      }
      return response.body();
    }

    private int node(String elementId) {
      Integer node = nodes.get(elementId);
      assertTrue(node != null, "no element with id " + elementId + " on the page, only " + nodes.keySet());
      return node;
    }

    private static String group(Pattern pattern, String body) {
      Matcher matcher = pattern.matcher(body);
      assertTrue(matcher.find(), "missing " + pattern + " in " + body);
      return matcher.group(1);
    }
  }
}
