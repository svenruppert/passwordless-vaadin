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

package junit.com.skadisquad.my.views;

import com.skadisquad.my.security.SessionBookkeeping;
import com.skadisquad.my.security.model.AppUser;
import com.skadisquad.my.security.roles.AuthorizationRole;
import com.skadisquad.my.security.services.SessionStoreProvider;
import com.skadisquad.my.views.SessionsView;
import eu.jsentinel.jcustos.audit.SessionRef;
import eu.jsentinel.jcustos.authorization.api.SubjectStores;
import eu.jsentinel.jcustos.authorization.api.tenant.TenantId;
import eu.jsentinel.jcustos.logout.SubjectId;
import eu.jsentinel.jcustos.session.JCustosVersion;
import eu.jsentinel.jcustos.session.SessionId;
import eu.jsentinel.jcustos.session.SessionRecord;
import eu.jsentinel.jcustos.session.SessionStatus;
import com.vaadin.browserless.BrowserlessTest;
import com.vaadin.flow.component.grid.Grid;
import junit.com.skadisquad.my.TestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("SessionsView — admin wrapper around SessionManagementView")
class SessionsViewBrowserlessTest extends BrowserlessTest {

  @BeforeEach
  void seedAdmin() {
    TestSupport.seedAdminAndResetBootstrap();
    SubjectStores.subjectStore().setCurrentSubject(
        new AppUser(1L, "Admin",
            EnumSet.of(AuthorizationRole.ADMIN, AuthorizationRole.TEAM)),
        AppUser.class);
  }

  @Test
  @DisplayName("NAV constant is 'admin/sessions'")
  void navConstant() {
    assertEquals("admin/sessions", SessionsView.NAV);
  }

  @Test
  @DisplayName("view instantiation does not throw — store binding sanity")
  void viewInstantiates() {
    SessionsView view = navigate(SessionsView.class);
    assertNotNull(view);
  }

  @Test
  @DisplayName("revoke callback flips the session's status to REVOKED")
  void revokeFlipsSessionStatus() throws Exception {
    Instant now = Instant.now();
    SessionRecord active = new SessionRecord(
        SessionBookkeeping.keyOf("test-session-1"),
        SubjectId.of("99"),
        TenantId.DEFAULT,
        now, now,
        JCustosVersion.INITIAL,
        SessionStatus.ACTIVE);
    SessionStoreProvider.sessionStore().save(active);

    // Invoke the private revoke(SessionRecord) on a fresh view instance
    // via reflection — the grid's per-row Revoke button dispatches there
    // when an admin clicks it.
    SessionsView view = navigate(SessionsView.class);
    java.lang.reflect.Method m = SessionsView.class
        .getDeclaredMethod("revoke", SessionRecord.class);
    m.setAccessible(true);
    m.invoke(view, active);

    SessionRecord updated = SessionStoreProvider.sessionStore()
        .findById(SessionBookkeeping.keyOf("test-session-1"))
        .orElseThrow();
    assertEquals(SessionStatus.REVOKED, updated.status(),
        "revoke callback must persist a REVOKED status on the SessionRecord");
  }

  @Test
  @DisplayName("the store keys a session by its reference, the raw id is not stored")
  void recordsAreKeyedByReference() {
    SessionId key = SessionBookkeeping.keyOf("raw-cookie-value-2");
    assertTrue(SessionRef.isReference(key.value()));
    assertFalse(key.value().contains("raw-cookie-value-2"));
  }

  @Test
  @DisplayName("the list shows only references, also for a record stored under a raw id")
  void listShowsReferencesOnly() {
    String raw = "legacy-raw-cookie-value-3";
    SessionStoreProvider.sessionStore().save(record(SessionId.of(raw), "77"));
    try {
      navigate(SessionsView.class);
      @SuppressWarnings("unchecked")
      Grid<SessionRecord> grid = $view(Grid.class).first();
      var tester = test(grid);
      boolean found = false;
      for (int row = 0; row < tester.size(); row++) {
        String shown = tester.getCellText(row, 0);
        assertFalse(shown.contains(raw), "a raw session id is never shown");
        assertTrue(SessionRef.isReference(shown), shown);
        found |= "77".equals(tester.getRow(row).subjectId().value());
      }
      assertTrue(found, "the legacy record is listed");
    } finally {
      SessionStoreProvider.sessionStore().delete(SessionId.of(raw));
    }
  }

  @Test
  @DisplayName("records under raw session ids of an earlier version are removed, references stay")
  void rawSessionIdRecordsAreRemoved() {
    SessionId raw = SessionId.of("legacy-raw-cookie-value-4");
    SessionId ref = SessionBookkeeping.keyOf("current-cookie-value-4");
    SessionStoreProvider.sessionStore().save(record(raw, "78"));
    SessionStoreProvider.sessionStore().save(record(ref, "78"));
    try {
      assertTrue(SessionBookkeeping.removeRawSessionIdRecords() >= 1);
      assertTrue(SessionStoreProvider.sessionStore().findById(raw).isEmpty());
      assertTrue(SessionStoreProvider.sessionStore().findById(ref).isPresent());
    } finally {
      SessionStoreProvider.sessionStore().delete(raw);
      SessionStoreProvider.sessionStore().delete(ref);
    }
  }

  private static SessionRecord record(SessionId id, String subject) {
    Instant now = Instant.now();
    return new SessionRecord(id, SubjectId.of(subject), TenantId.DEFAULT, now, now,
        JCustosVersion.INITIAL, SessionStatus.ACTIVE);
  }
}
