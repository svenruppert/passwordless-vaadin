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
package com.skadisquad.my.security;

import com.skadisquad.my.security.model.AppUser;
import com.skadisquad.my.views.AppLoginView;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import eu.jsentinel.jcustos.authorization.api.SubjectStores;
import eu.jsentinel.jcustos.logout.LogoutScope;
import eu.jsentinel.jcustos.logout.LogoutService;
import eu.jsentinel.jcustos.logout.vaadin.DefaultVaadinLogoutGateway;
import eu.jsentinel.jcustos.logout.vaadin.VaadinLogoutService;

/**
 * The one sign-out of the application. The bootstrap registers it with jCustos
 * ({@code .logout(...)}), so {@code JCustosServiceResolver.logoutService()} and the layout's
 * "Sign out" button end a session the same way:
 * <ol>
 *   <li>the session record in the jCustos session store is marked revoked,</li>
 *   <li>the subject is cleared from the session,</li>
 *   <li>the browser is sent to the login,</li>
 *   <li>the HTTP session is invalidated and the Vaadin session closed - the old session
 *       cookie names a session that no longer exists.</li>
 * </ol>
 */
public final class AppLogout {

  private static final VaadinLogoutService<AppUser> SERVICE = create();

  private AppLogout() {
  }

  /** The shared logout service. */
  @SuppressFBWarnings(value = "MS_EXPOSE_REP",
      justification = "one logout service for the application by design; jCustos holds the "
          + "same instance in its resolver, and the service is safe for concurrent use")
  public static LogoutService service() {
    return SERVICE;
  }

  private static VaadinLogoutService<AppUser> create() {
    VaadinLogoutService<AppUser> service = new VaadinLogoutService<>(
        SubjectStores.subjectStore(), AppUser.class,
        new DefaultVaadinLogoutGateway(),
        "/" + AppLoginView.NAV,
        /* closeVaadinSession= */ true,
        /* invalidateHttpSession= */ true);
    // runs before the HTTP session is invalidated, while its id is still readable
    service.addListener((subjectId, sessionId, scope) -> {
      if (scope == LogoutScope.CurrentSession) {
        SessionBookkeeping.endCurrentSession();
      }
    });
    return service;
  }
}
