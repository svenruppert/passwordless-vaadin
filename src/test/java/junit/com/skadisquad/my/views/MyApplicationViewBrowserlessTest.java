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

import com.skadisquad.my.domain.Application;
import com.skadisquad.my.domain.ApplicationStatus;
import com.skadisquad.my.security.model.AppUser;
import com.skadisquad.my.security.model.UserDirectoryProvider;
import com.skadisquad.my.security.roles.AuthorizationRole;
import com.skadisquad.my.service.ApplicationError;
import com.skadisquad.my.service.ApplicationService;
import com.skadisquad.my.views.AppLoginView;
import com.skadisquad.my.views.MyApplicationView;
import com.skadisquad.my.views.PublicHomeView;
import com.svenruppert.functional.result.Result;
import com.vaadin.browserless.BrowserlessTest;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import eu.jsentinel.jcustos.authorization.api.SubjectStores;
import junit.com.skadisquad.my.ApplicationSamples;
import junit.com.skadisquad.my.TestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;

import static junit.com.skadisquad.my.TestSupport.actingAs;
import static junit.com.skadisquad.my.TestSupport.callAs;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("MyApplicationView — draft, autosave, submit, withdraw, access")
class MyApplicationViewBrowserlessTest extends BrowserlessTest {

  private static final AppUser FINN =
      new AppUser(22L, "Finn", EnumSet.of(AuthorizationRole.APPLICANT));

  private ApplicationService applications;

  @BeforeEach
  void setUp() {
    TestSupport.seedAdminAndResetBootstrap();
    applications = TestSupport.freshApplications();
    SubjectStores.subjectStore().deleteCurrentSubject(AppUser.class);
  }

  @Test
  @DisplayName("anonymous visit reroutes to /login")
  void anonymousReroutedToLogin() {
    navigate(MyApplicationView.NAV, AppLoginView.class);
  }

  @Test
  @DisplayName("team member without APPLICANT is rerouted to the start page")
  void teamMemberReroutedHome() {
    SubjectStores.subjectStore().setCurrentSubject(
        new AppUser(21L, "Tove", EnumSet.of(AuthorizationRole.TEAM)), AppUser.class);
    navigate(MyApplicationView.NAV, PublicHomeView.class);
  }

  @Test
  @DisplayName("applicant sees the title and gets a draft created on first visit")
  void firstVisitCreatesDraft() {
    signIn();
    navigate(MyApplicationView.class);
    assertEquals("My application", findInView(H1.class).single().getText());
    Application draft = own().getOrThrow();
    assertEquals(ApplicationStatus.DRAFT, draft.status());
    assertEquals("Finn", draft.content().contact().name());
  }

  @Test
  @DisplayName("every change is saved to the draft right away")
  void autosave() {
    signIn();
    navigate(MyApplicationView.class);
    TextField timeframe = findInView(TextField.class).all().stream()
        .filter(f -> "Preferred time frame".equals(f.getLabel())).findFirst().orElseThrow();
    test(timeframe).setValue("February 2027");
    TextArea why = findInView(TextArea.class).all().stream()
        .filter(f -> "Why this training?".equals(f.getLabel())).findFirst().orElseThrow();
    test(why).setValue("Cold and quiet.");

    Application stored = own().getOrThrow();
    assertEquals("February 2027", stored.content().scope().timeframe());
    assertEquals("Cold and quiet.", stored.content().motivation().why());
  }

  @Test
  @DisplayName("an incomplete form is not submitted")
  void incompleteNotSubmitted() {
    signIn();
    navigate(MyApplicationView.class);
    test(findInView(Button.class).id(MyApplicationView.ID_SUBMIT)).click();
    assertEquals(ApplicationStatus.DRAFT, own().getOrThrow().status());
  }

  @Test
  @DisplayName("a complete form is submitted, becomes read-only and can be withdrawn")
  void submitAndWithdraw() {
    actingAs(FINN, () -> {
      applications.openOrCreate("finn@example.org").getOrThrow();
      applications.saveDraft(ApplicationSamples.complete("Finn", "finn@example.org")).getOrThrow();
    });
    signIn();
    navigate(MyApplicationView.class);

    test(findInView(Button.class).id(MyApplicationView.ID_SUBMIT)).click();
    assertEquals(ApplicationStatus.SUBMITTED,
        own().getOrThrow().status());
    assertTrue(findInView(TextArea.class).all().stream().allMatch(TextArea::isReadOnly),
        "after submitting the form is read-only");
    assertTrue(findInView(Button.class).withId(MyApplicationView.ID_SUBMIT).all().isEmpty());

    test(findInView(Button.class).id(MyApplicationView.ID_WITHDRAW)).click();
    test(find(ConfirmDialog.class).single()).confirm();
    assertEquals(ApplicationStatus.DRAFT, own().getOrThrow().status());
    assertFalse(findInView(TextArea.class).all().getFirst().isReadOnly());
  }

  @Test
  @DisplayName("the team's decision and note are shown to the applicant")
  void decisionIsShown() {
    actingAs(FINN, () -> {
      applications.openOrCreate("finn@example.org").getOrThrow();
      applications.submit(ApplicationSamples.complete("Finn", "finn@example.org")).getOrThrow();
    });
    actingAs(TestSupport.teamMember(90L, "Team"), () -> applications
        .decide(FINN.id(), ApplicationStatus.ACCEPTED, "See you in March.").getOrThrow());
    signIn();
    navigate(MyApplicationView.class);

    String note = findInView(com.vaadin.flow.component.html.Div.class)
        .id(MyApplicationView.ID_STATUS_NOTE).getElement().getTextRecursively();
    assertTrue(note.contains("Accepted"), note);
    assertTrue(note.contains("See you in March."), note);
    assertTrue(findInView(Button.class).withId(MyApplicationView.ID_WITHDRAW).all().isEmpty(),
        "a decided application cannot be withdrawn");
  }

  @Test
  @DisplayName("'Delete account and data' removes application and account")
  void deleteAccount() {
    UserDirectoryProvider.directory().addUser("finn@example.org", "Nordlicht-2027-Basislager", FINN);
    signIn();
    navigate(MyApplicationView.class);
    assertTrue(own().isSuccess());

    test(findInView(Button.class).id(MyApplicationView.ID_DELETE_ACCOUNT)).click();
    test(find(ConfirmDialog.class).single()).confirm();

    assertEquals(ApplicationError.NOT_FOUND, own().fold(a -> null, e -> e));
    assertFalse(UserDirectoryProvider.directory().hasUsername("finn@example.org"));
    assertTrue(UserDirectoryProvider.directory().findById(FINN.id()).isEmpty());
  }

  /** Finn's application, read as Finn (also after the logout of the account deletion). */
  private Result<Application, ApplicationError> own() {
    return callAs(FINN, () -> applications.findOwn());
  }

  private static void signIn() {
    SubjectStores.subjectStore().setCurrentSubject(FINN, AppUser.class);
  }
}
