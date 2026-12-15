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

package junit.com.skadisquad.my.service;

import com.skadisquad.my.security.model.AppUser;
import com.skadisquad.my.security.model.InMemoryUserDirectoryPersistence;
import com.skadisquad.my.security.model.PersistentUserDirectory;
import com.skadisquad.my.security.roles.AuthorizationRole;
import com.skadisquad.my.service.AccountService;
import com.skadisquad.my.service.ApplicationService;
import com.skadisquad.my.service.InMemoryApplicationRepository;
import eu.jsentinel.jcustos.authorization.api.tenant.TenantId;
import eu.jsentinel.jcustos.credential.password.bouncycastle.BouncyCastleHashingServices;
import eu.jsentinel.jcustos.logout.SubjectId;
import eu.jsentinel.jcustos.session.InMemorySessionStore;
import eu.jsentinel.jcustos.session.JCustosVersion;
import eu.jsentinel.jcustos.session.SessionId;
import eu.jsentinel.jcustos.session.SessionRecord;
import eu.jsentinel.jcustos.session.SessionStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("AccountService — 'Konto und Daten löschen'")
class AccountServiceTest {

  @Test
  @DisplayName("removes application, account and the subject's sessions, nothing of others")
  void deletesEverythingOfTheSubject() {
    PersistentUserDirectory directory = new PersistentUserDirectory(
        new InMemoryUserDirectoryPersistence(), BouncyCastleHashingServices.modern());
    ApplicationService applications =
        new ApplicationService(new InMemoryApplicationRepository(), Clock.systemUTC());
    InMemorySessionStore sessions = new InMemorySessionStore();

    AppUser finn = new AppUser(1L, "Finn", EnumSet.of(AuthorizationRole.APPLICANT));
    AppUser tove = new AppUser(2L, "Tove", EnumSet.of(AuthorizationRole.APPLICANT));
    directory.addUser("finn@example.org", "Nordlicht-2027-Basislager", finn);
    directory.addUser("tove@example.org", "Nordlicht-2027-Basislager", tove);
    applications.openOrCreate(1L, "Finn", "finn@example.org");
    applications.openOrCreate(2L, "Tove", "tove@example.org");
    sessions.save(session("s1", finn));
    sessions.save(session("s2", finn));
    sessions.save(session("s3", tove));

    int removed = new AccountService(() -> directory, () -> applications, () -> sessions)
        .deleteAccount(finn);

    assertEquals(2, removed);
    assertFalse(directory.hasUsername("finn@example.org"));
    assertTrue(directory.findById(1L).isEmpty());
    assertTrue(applications.findOwn(1L).isEmpty());
    assertTrue(sessions.findBySubject(TenantId.DEFAULT, SubjectId.of("1")).isEmpty());

    assertTrue(directory.hasUsername("tove@example.org"));
    assertTrue(applications.findOwn(2L).isPresent());
    assertEquals(1, sessions.findBySubject(TenantId.DEFAULT, SubjectId.of("2")).size());
  }

  private static SessionRecord session(String id, AppUser user) {
    Instant now = Instant.now();
    return new SessionRecord(SessionId.of(id), SubjectId.of(String.valueOf(user.id())),
        TenantId.DEFAULT, now, now, JCustosVersion.INITIAL, SessionStatus.ACTIVE);
  }
}
