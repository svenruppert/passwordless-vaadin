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

import com.skadisquad.my.security.model.AppUser;
import com.skadisquad.my.security.roles.AuthorizationRole;
import com.skadisquad.my.views.AppLoginView;
import com.skadisquad.my.views.PublicHomeView;
import com.skadisquad.my.views.TeamView;
import com.vaadin.browserless.BrowserlessTest;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H3;
import eu.jsentinel.jcustos.authorization.api.SubjectStores;
import junit.com.skadisquad.my.TestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("TeamView — team-only placeholder")
class TeamViewBrowserlessTest extends BrowserlessTest {

  @BeforeEach
  void seedAdmin() {
    TestSupport.seedAdminAndResetBootstrap();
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
  @DisplayName("team member sees heading and the empty state")
  void teamMemberSeesPlaceholder() {
    SubjectStores.subjectStore().setCurrentSubject(
        new AppUser(32L, "Tove", EnumSet.of(AuthorizationRole.TEAM)), AppUser.class);

    navigate(TeamView.class);

    assertEquals("Team", $view(H1.class).first().getText());
    assertEquals("No applications yet", $view(H3.class).first().getText());
  }
}
