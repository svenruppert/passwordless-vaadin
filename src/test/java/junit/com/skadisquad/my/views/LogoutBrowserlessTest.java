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

import com.skadisquad.my.security.AppLogout;
import com.skadisquad.my.security.SessionBookkeeping;
import com.skadisquad.my.security.model.AppUser;
import com.skadisquad.my.security.model.UserDirectoryProvider;
import com.skadisquad.my.security.roles.AuthorizationRole;
import com.skadisquad.my.security.services.SessionStoreProvider;
import com.skadisquad.my.views.AppLoginView;
import com.skadisquad.my.views.MainLayout;
import com.skadisquad.my.views.MyApplicationView;
import com.skadisquad.my.views.TeamView;
import com.vaadin.browserless.BrowserlessTest;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.server.VaadinSession;
import com.vaadin.flow.server.VaadinSessionState;
import com.vaadin.flow.server.WrappedSession;
import eu.jsentinel.jcustos.authorization.LoginView;
import eu.jsentinel.jcustos.authorization.api.JCustosServiceResolver;
import eu.jsentinel.jcustos.authorization.api.SubjectStores;
import eu.jsentinel.jcustos.logout.LogoutService;
import eu.jsentinel.jcustos.session.SessionId;
import eu.jsentinel.jcustos.session.SessionRecord;
import eu.jsentinel.jcustos.session.SessionStatus;
import junit.com.skadisquad.my.TestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Sign out — subject, session record, HTTP and Vaadin session end")
class LogoutBrowserlessTest extends BrowserlessTest {

  private static final String PASSWORD = "Nordlicht-2027-Basislager";
  private static final AppUser FINN =
      new AppUser(41L, "Finn", EnumSet.of(AuthorizationRole.APPLICANT));
  private static final AppUser TOVE =
      new AppUser(42L, "Tove", EnumSet.of(AuthorizationRole.TEAM));

  private final List<SessionId> revokedIds = new ArrayList<>();

  @BeforeEach
  void setUp() {
    TestSupport.seedAdminAndResetBootstrap();
    TestSupport.freshApplications();
    SubjectStores.subjectStore().deleteCurrentSubject(AppUser.class);
  }

  /**
   * The mock HTTP sessions of Browserless number their ids per JVM, and the session store
   * lives on disk: a revoked record left behind would end the session of the same number in a
   * later test or test run.
   */
  @AfterEach
  void removeRevokedRecords() {
    revokedIds.forEach(SessionStoreProvider.sessionStore()::delete);
  }

  @Test
  @DisplayName("the bootstrap registers the application's logout service with jCustos")
  void logoutServiceRegistered() {
    LogoutService registered = JCustosServiceResolver.findLogoutService().orElseThrow();
    assertSame(AppLogout.service(), registered);
  }

  @Test
  @DisplayName("an applicant's sign-out revokes the record, ends the sessions, /my-application goes to /login")
  void applicantSignsOut() {
    signOutAndCheck(FINN, MyApplicationView.class, MyApplicationView.NAV);
  }

  @Test
  @DisplayName("a team member's sign-out ends the sessions, /team goes to /login")
  void teamMemberSignsOut() {
    signOutAndCheck(TOVE, TeamView.class, TeamView.NAV);
  }

  @Test
  @DisplayName("a login through /login records the session under its rotated id, sign-out revokes it")
  void loginRecordsTheRotatedSession() {
    UserDirectoryProvider.directory().addUser("finn@example.org", PASSWORD, FINN);
    navigate(AppLoginView.class);
    test($(TextField.class).id(LoginView.TF_USERNAME_ID)).setValue("finn@example.org");
    test($(PasswordField.class).id(LoginView.PF_PASSWORD_ID)).setValue(PASSWORD);
    test($(Button.class).id(LoginView.BTN_LOGIN_ID)).click();

    assertInstanceOf(MyApplicationView.class, getCurrentView());
    WrappedSession httpSession = VaadinSession.getCurrent().getSession();
    SessionId sessionId = SessionBookkeeping.keyOf(httpSession.getId());
    revokedIds.add(sessionId);
    assertEquals(SessionStatus.ACTIVE, record(sessionId).status(),
        "the record carries the id the session has after the login");

    test($(Button.class).id(MainLayout.ID_SIGN_OUT)).click();

    assertEquals(SessionStatus.REVOKED, record(sessionId).status());
    assertTrue(invalidated(httpSession));
  }

  @Test
  @DisplayName("sign-out sends an English session to /login?lang=en, the login stays English")
  void signOutKeepsEnglish() {
    assertLanguageSurvives(Locale.ENGLISH, "Sign in");
  }

  @Test
  @DisplayName("sign-out sends a German session to /login?lang=de, the login stays German")
  void signOutKeepsGerman() {
    assertLanguageSurvives(Locale.GERMAN, "Anmelden");
  }

  private void assertLanguageSurvives(Locale language, String loginText) {
    SubjectStores.subjectStore().setCurrentSubject(FINN, AppUser.class);
    navigate(MyApplicationView.NAV + "?lang=" + language.getLanguage(), MyApplicationView.class);
    UI ui = UI.getCurrent();
    assertEquals(language.getLanguage(), ui.getLocale().getLanguage());

    String target = AppLogout.loginTarget();
    assertEquals("/" + AppLoginView.NAV + "?lang=" + language.getLanguage(), target);

    test($(Button.class).id(MainLayout.ID_SIGN_OUT)).click();
    assertTrue(SubjectStores.subjectStore().currentSubject(AppUser.class).isEmpty());

    navigate(target.substring(1), AppLoginView.class);
    String page = getCurrentView().getElement().getTextRecursively();
    assertTrue(page.contains(loginText), page);
  }

  private <T extends Component> void signOutAndCheck(AppUser user, Class<T> protectedView,
      String route) {
    SubjectStores.subjectStore().setCurrentSubject(user, AppUser.class);
    SessionBookkeeping.recordCurrentSession(user);
    navigate(route, protectedView);
    VaadinSession vaadin = VaadinSession.getCurrent();
    WrappedSession httpSession = vaadin.getSession();
    SessionId sessionId = SessionBookkeeping.keyOf(httpSession.getId());
    revokedIds.add(sessionId);
    assertEquals(SessionStatus.ACTIVE, record(sessionId).status());

    test($(Button.class).id(MainLayout.ID_SIGN_OUT)).click();

    assertTrue(SubjectStores.subjectStore().currentSubject(AppUser.class).isEmpty(),
        "the subject is cleared");
    assertEquals(SessionStatus.REVOKED, record(sessionId).status(),
        "the jCustos session record is revoked");
    assertNotEquals(VaadinSessionState.OPEN, vaadin.getState(),
        "the Vaadin session is closed");
    assertTrue(invalidated(httpSession), "the HTTP session is invalidated");
    navigate(route, AppLoginView.class);
  }

  private static SessionRecord record(SessionId id) {
    return SessionStoreProvider.sessionStore().findById(id).orElseThrow();
  }

  private static boolean invalidated(WrappedSession httpSession) {
    try {
      httpSession.getAttributeNames();
      return false;
    } catch (IllegalStateException invalidated) {
      return true;
    }
  }
}
