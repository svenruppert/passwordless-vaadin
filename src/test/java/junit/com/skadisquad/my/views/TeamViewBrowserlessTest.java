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
import com.skadisquad.my.security.roles.AuthorizationRole;
import com.skadisquad.my.service.ApplicationService;
import com.skadisquad.my.views.AppLoginView;
import com.skadisquad.my.views.PublicHomeView;
import com.skadisquad.my.views.TeamView;
import com.vaadin.browserless.BrowserlessTest;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.textfield.TextArea;
import eu.jsentinel.jcustos.authorization.api.SubjectStores;
import junit.com.skadisquad.my.ApplicationSamples;
import junit.com.skadisquad.my.TestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;

import static junit.com.skadisquad.my.TestSupport.actingAs;
import static junit.com.skadisquad.my.TestSupport.applicant;
import static junit.com.skadisquad.my.TestSupport.teamMember;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("TeamView — list, filter, detail, status changes, access")
class TeamViewBrowserlessTest extends BrowserlessTest {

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
    navigate(TeamView.NAV, AppLoginView.class);
  }

  @Test
  @DisplayName("applicant is rerouted to the start page")
  void applicantReroutedHome() {
    SubjectStores.subjectStore().setCurrentSubject(
        new AppUser(31L, "Finn", EnumSet.of(AuthorizationRole.APPLICANT)), AppUser.class);
    navigate(TeamView.NAV, PublicHomeView.class);
  }

  @Test
  @DisplayName("the list shows submitted applications only, never drafts")
  void listShowsNoDrafts() {
    actingAs(applicant(1L, "Draft Person"),
        () -> applications.openOrCreate("draft@example.org").getOrThrow());
    submit(2L, "Sent Person");
    signInTeam();

    navigate(TeamView.class);
    assertEquals("Applications", findInView(H1.class).single().getText());
    Grid<Application> grid = grid();
    assertEquals(1, test(grid).size());
    assertEquals("Sent Person", test(grid).getCellText(0, 0));
    assertEquals("No information", test(grid).getCellText(0, 4));
  }

  @Test
  @DisplayName("the status filter narrows the list")
  void filter() {
    submit(2L, "Sent Person");
    submit(3L, "Reviewed Person");
    actingAs(teamMember(33L, "Team"), () -> applications.startReview(3L).getOrThrow());
    signInTeam();
    navigate(TeamView.class);

    test(findInView(Button.class).id("team-filter-in_review")).click();
    assertEquals(1, test(grid()).size());
    assertEquals("Reviewed Person", test(grid()).getCellText(0, 0));
    test(findInView(Button.class).id("team-filter-all")).click();
    assertEquals(2, test(grid()).size());
  }

  @Test
  @DisplayName("the detail dialog shows health data and sets review and decision with note")
  void reviewAndDecide() {
    actingAs(applicant(2L, "Sent Person"), () -> {
      applications.openOrCreate("sent@example.org").getOrThrow();
      applications.submit(ApplicationSamples.completeWithHealthData("Sent Person",
          "sent@example.org")).getOrThrow();
    });
    signInTeam();
    navigate(TeamView.class);
    assertEquals("Information given", test(grid()).getCellText(0, 4));

    test(grid()).clickRow(0);
    Dialog dialog = find(Dialog.class).single();
    String text = dialog.getElement().getTextRecursively();
    assertTrue(text.contains("hazelnuts"), "health data is visible to the team");

    test(find(Button.class, dialog).id(TeamView.ID_REVIEW)).click();
    assertEquals(ApplicationStatus.IN_REVIEW, applications.findForTeam(2L).getOrThrow().status());

    test(grid()).clickRow(0);
    Dialog second = find(Dialog.class).single();
    test(find(TextArea.class, second).id(TeamView.ID_NOTE)).setValue("Welcome aboard!");
    test(find(Button.class, second).id(TeamView.ID_ACCEPT)).click();

    Application decided = applications.findForTeam(2L).getOrThrow();
    assertEquals(ApplicationStatus.ACCEPTED, decided.status());
    assertEquals("Welcome aboard!", decided.decisionNote());
  }

  @SuppressWarnings("unchecked")
  private Grid<Application> grid() {
    return (Grid<Application>) findInView(Grid.class).id(TeamView.ID_GRID);
  }

  private void submit(long owner, String name) {
    String email = "p" + owner + "@example.org";
    actingAs(applicant(owner, name), () -> {
      applications.openOrCreate(email).getOrThrow();
      applications.submit(ApplicationSamples.complete(name, email)).getOrThrow();
    });
  }

  private static void signInTeam() {
    SubjectStores.subjectStore().setCurrentSubject(
        new AppUser(32L, "Tove", EnumSet.of(AuthorizationRole.TEAM)), AppUser.class);
  }
}
