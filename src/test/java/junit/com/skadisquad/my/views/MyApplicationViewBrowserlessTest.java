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
import com.skadisquad.my.views.MyApplicationView;
import com.skadisquad.my.views.PublicHomeView;
import com.vaadin.browserless.BrowserlessTest;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import eu.jsentinel.jcustos.authorization.api.SubjectStores;
import junit.com.skadisquad.my.TestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("MyApplicationView — applicant-only placeholder")
class MyApplicationViewBrowserlessTest extends BrowserlessTest {

  @BeforeEach
  void seedAdmin() {
    TestSupport.seedAdminAndResetBootstrap();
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
  @DisplayName("applicant sees heading, own name and the empty state")
  void applicantSeesPlaceholder() {
    SubjectStores.subjectStore().setCurrentSubject(
        new AppUser(22L, "Finn", EnumSet.of(AuthorizationRole.APPLICANT)), AppUser.class);

    navigate(MyApplicationView.class);

    assertEquals("My application", $view(H1.class).first().getText());
    assertEquals("Signed in as Finn", $view(Paragraph.class).first().getText());
    assertEquals("No application yet", $view(H3.class).first().getText());
  }
}
