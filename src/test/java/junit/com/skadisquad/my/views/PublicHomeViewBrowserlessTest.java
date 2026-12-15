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
import com.skadisquad.my.views.RegisterView;
import com.vaadin.browserless.BrowserlessTest;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.router.RouterLink;
import eu.jsentinel.jcustos.authorization.api.SubjectStores;
import junit.com.skadisquad.my.TestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("PublicHomeView — hero and calls to action")
class PublicHomeViewBrowserlessTest extends BrowserlessTest {

  @BeforeEach
  void seedAdmin() {
    TestSupport.seedAdminAndResetBootstrap();
    SubjectStores.subjectStore().deleteCurrentSubject(AppUser.class);
  }

  @Test
  @DisplayName("anonymous visitor: title, 'Start your application' to /register, link to /login")
  void anonymousVisitor() {
    navigate(PublicHomeView.class);
    assertEquals("Your wayto base camp", findInView(H1.class).single().getElement().getTextRecursively());

    RouterLink start = findInView(RouterLink.class).all().stream()
        .filter(link -> link.getElement().getTextRecursively().contains("Start your application"))
        .findFirst().orElseThrow();
    assertEquals(RegisterView.NAV, start.getHref());
    assertTrue(findInView(RouterLink.class).all().stream()
        .anyMatch(link -> AppLoginView.NAV.equals(link.getHref())));
  }

  @Test
  @DisplayName("signed-in applicant is led to the own application")
  void applicantCta() {
    SubjectStores.subjectStore().setCurrentSubject(
        new AppUser(3L, "Finn", EnumSet.of(AuthorizationRole.APPLICANT)), AppUser.class);
    navigate(PublicHomeView.class);
    assertTrue(findInView(RouterLink.class).all().stream()
        .anyMatch(link -> MyApplicationView.NAV.equals(link.getHref())
            && link.getElement().getTextRecursively().contains("To my application")),
        () -> findInView(RouterLink.class).all().stream()
            .map(l -> l.getHref() + "=" + l.getElement().getTextRecursively()).toList().toString());
  }

  @Test
  @DisplayName("PublicHomeView.NAV is the empty string — guards against route drift")
  void navConstantIsEmptyRoute() {
    assertEquals("", PublicHomeView.NAV);
  }
}
