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

package com.skadisquad.my.service;

import com.skadisquad.my.security.model.AppUser;
import com.skadisquad.my.security.model.UserDirectory;
import com.skadisquad.my.security.model.UserDirectoryProvider;
import com.skadisquad.my.security.services.SessionStoreProvider;
import com.skadisquad.my.security.services.VersionBumper;
import com.svenruppert.dependencies.core.logger.HasLogger;
import com.svenruppert.functional.result.Result;
import eu.jsentinel.jcustos.authorization.api.tenant.TenantId;
import eu.jsentinel.jcustos.logout.SubjectId;
import eu.jsentinel.jcustos.session.SessionRecord;
import eu.jsentinel.jcustos.session.SessionStore;

import java.util.Objects;
import java.util.function.Supplier;

import static com.skadisquad.my.security.roles.AuthorizationRole.APPLICANT;

/**
 * "Konto und Daten löschen": removes the application, the account and
 * every recorded session of the signed-in applicant — always the caller's
 * own account, checked through the {@link AccessGuard}. The view logs the
 * current browser session out afterwards.
 */
public final class AccountService implements HasLogger {

  private final Supplier<UserDirectory> directory;
  private final Supplier<ApplicationService> applications;
  private final Supplier<SessionStore> sessions;
  private final AccessGuard guard;

  public AccountService(Supplier<UserDirectory> directory,
                        Supplier<ApplicationService> applications,
                        Supplier<SessionStore> sessions,
                        AccessGuard guard) {
    this.directory = Objects.requireNonNull(directory, "directory");
    this.applications = Objects.requireNonNull(applications, "applications");
    this.sessions = Objects.requireNonNull(sessions, "sessions");
    this.guard = Objects.requireNonNull(guard, "guard");
  }

  /** Production wiring through the providers. */
  public static AccountService standard() {
    return new AccountService(UserDirectoryProvider::directory,
        ApplicationServiceProvider::service,
        SessionStoreProvider::sessionStore,
        AccessGuard.signedInSubject());
  }

  /**
   * Deletes the caller's application, account and sessions; returns the
   * number of removed sessions.
   */
  public Result<Integer, ApplicationError> deleteAccount() {
    return guard.require(APPLICANT, "deleteAccount").flatMap(user ->
        applications.get().deleteOwn().map(ignored -> {
          directory.get().deleteUser(user.id());
          int removedSessions = deleteSessions(user);
          // Any other open browser session of this subject fails the version check next time.
          VersionBumper.bump(user);
          logger().info("Account {} deleted together with its application and {} sessions",
              user.id(), removedSessions);
          return removedSessions;
        }));
  }

  private int deleteSessions(AppUser user) {
    try {
      SessionStore store = sessions.get();
      int removed = 0;
      for (SessionRecord record : store.findBySubject(TenantId.DEFAULT,
          SubjectId.of(String.valueOf(user.id())))) {
        if (store.delete(record.sessionId())) {
          removed++;
        }
      }
      return removed;
    } catch (RuntimeException failure) {
      logger().warn("Could not remove stored sessions of account {}", user.id(), failure);
      return 0;
    }
  }
}
