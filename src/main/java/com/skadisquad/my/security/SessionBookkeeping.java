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
import com.skadisquad.my.security.services.SessionStoreProvider;
import com.svenruppert.dependencies.core.logger.HasLogger;
import eu.jsentinel.jcustos.authorization.api.tenant.TenantId;
import eu.jsentinel.jcustos.logout.SubjectId;
import eu.jsentinel.jcustos.session.JCustosVersion;
import eu.jsentinel.jcustos.session.SessionId;
import eu.jsentinel.jcustos.session.SessionRecord;
import eu.jsentinel.jcustos.session.SessionStatus;
import eu.jsentinel.jcustos.session.SessionStore;
import com.vaadin.flow.server.VaadinSession;
import com.vaadin.flow.server.WrappedSession;

import java.time.Clock;
import java.time.Instant;

/**
 * Records the current HTTP session of a freshly signed-in subject in the
 * jCustos {@code SessionStore}, so it shows up in the sessions view and can
 * be revoked (and removed when the account is deleted).
 */
public final class SessionBookkeeping {

  private SessionBookkeeping() {
  }

  public static void recordCurrentSession(AppUser user) {
    try {
      VaadinSession vaadin = VaadinSession.getCurrent();
      if (vaadin == null || user == null) {
        return;
      }
      WrappedSession wrapped = vaadin.getSession();
      String sessionId = wrapped == null ? null : wrapped.getId();
      if (sessionId == null) {
        return;
      }
      Instant now = Instant.now(Clock.systemUTC());
      SessionStoreProvider.sessionStore().save(new SessionRecord(
          SessionId.of(sessionId),
          SubjectId.of(user.id().toString()),
          TenantId.DEFAULT,
          now, now,
          JCustosVersion.INITIAL,
          SessionStatus.ACTIVE));
    } catch (RuntimeException failure) {
      // session bookkeeping must not block login
      HasLogger.staticLogger().debug("Session bookkeeping skipped: {}", failure.toString());
    }
  }

  /**
   * Marks the record of the current HTTP session {@link SessionStatus#REVOKED} on sign-out.
   * The record is kept, as jCustos keeps revoked records: the session list shows the session
   * as ended, and the per-request check of every node refuses the old session cookie even if
   * the container still knew the session.
   *
   * @return whether a record was found and revoked
   */
  public static boolean endCurrentSession() {
    try {
      VaadinSession vaadin = VaadinSession.getCurrent();
      WrappedSession wrapped = vaadin == null ? null : vaadin.getSession();
      String sessionId = wrapped == null ? null : wrapped.getId();
      if (sessionId == null) {
        return false;
      }
      SessionStore store = SessionStoreProvider.sessionStore();
      return store.findById(SessionId.of(sessionId))
          .map(open -> {
            store.save(open.withStatus(SessionStatus.REVOKED)
                .withLastActivityAt(Instant.now(Clock.systemUTC())));
            return true;
          })
          .orElse(false);
    } catch (RuntimeException failure) {
      // the sign-out itself (subject cleared, session invalidated) must go on
      HasLogger.staticLogger().warn("Session record not revoked on sign-out: {}",
          failure.getClass().getName());
      return false;
    }
  }
}
