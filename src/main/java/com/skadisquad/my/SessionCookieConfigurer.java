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

import com.svenruppert.dependencies.core.logger.HasLogger;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.SessionCookieConfig;
import jakarta.servlet.annotation.WebListener;

/**
 * Gives the HTTP session cookie an application-specific name instead of
 * the container default {@code JSESSIONID}.
 *
 * <p>Browsers store cookies per host, not per port. Two applications on
 * {@code localhost} that both use {@code JSESSIONID} overwrite each
 * other's session id, and Vaadin silently starts a fresh session. A
 * unique name avoids that.
 *
 * <p>Registered via {@link WebListener @WebListener}, so it applies in
 * both run modes — the WAR on {@code jetty:run} and the embedded-Jetty
 * fat-jar — before the first session is created.
 */
@WebListener
public class SessionCookieConfigurer
    implements ServletContextListener, HasLogger {

  /** Name of the session cookie of my.skadisquad.com. */
  public static final String SESSION_COOKIE_NAME = "SKADIMY_SESSION";

  @Override
  public void contextInitialized(ServletContextEvent event) {
    SessionCookieConfig config = event.getServletContext().getSessionCookieConfig();
    config.setName(SESSION_COOKIE_NAME);
    config.setHttpOnly(true);
    logger().info("Session cookie name set to {}", SESSION_COOKIE_NAME);
  }
}
