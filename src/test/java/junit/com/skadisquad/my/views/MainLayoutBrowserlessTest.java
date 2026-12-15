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
import com.skadisquad.my.views.MainLayout;
import com.skadisquad.my.views.PublicHomeView;
import com.vaadin.browserless.BrowserlessTest;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasText;
import com.vaadin.flow.component.html.Nav;
import eu.jsentinel.jcustos.authorization.api.SubjectStores;
import junit.com.skadisquad.my.TestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("MainLayout — navigation follows the subject's permissions")
class MainLayoutBrowserlessTest extends BrowserlessTest {

  @BeforeEach
  void seedAdminAndClearSubject() {
    TestSupport.seedAdminAndResetBootstrap();
    SubjectStores.subjectStore().deleteCurrentSubject(AppUser.class);
  }

  @Test
  @DisplayName("anonymous: website link and 'Sign in'")
  void anonymous() {
    List<String> nav = navTexts();
    assertTrue(nav.contains("To the website"), nav.toString());
    assertTrue(nav.contains("Sign in"), nav.toString());
    assertFalse(nav.contains("My application"));
    assertFalse(nav.contains("Sign out"));
  }

  @Test
  @DisplayName("applicant: own application and 'Sign out', no team or admin entries")
  void applicant() {
    signIn(AuthorizationRole.APPLICANT);
    List<String> nav = navTexts();
    assertTrue(nav.contains("My application"), nav.toString());
    assertTrue(nav.contains("Sign out"), nav.toString());
    assertFalse(nav.contains("Applications"));
    assertFalse(nav.contains("Roles"));
    assertFalse(nav.contains("To the website"));
  }

  @Test
  @DisplayName("team: the applications list, no own application")
  void team() {
    signIn(AuthorizationRole.TEAM);
    List<String> nav = navTexts();
    assertTrue(nav.contains("Applications"), nav.toString());
    assertFalse(nav.contains("My application"));
    assertFalse(nav.contains("Roles"));
  }

  @Test
  @DisplayName("admin: administration entries")
  void admin() {
    signIn(AuthorizationRole.ADMIN, AuthorizationRole.TEAM);
    List<String> nav = navTexts();
    assertTrue(nav.containsAll(List.of("Applications", "Audit log", "Sessions", "Roles")),
        nav.toString());
  }

  @Test
  @DisplayName("the footer links to the website's privacy notice and imprint")
  void footer() {
    navigate(PublicHomeView.class);
    MainLayout layout = find(MainLayout.class).single();
    String html = layout.getElement().getOuterHTML();
    assertTrue(html.contains("https://skadisquad.com/datenschutz/"));
    assertTrue(html.contains("https://skadisquad.com/impressum/"));
  }

  private List<String> navTexts() {
    navigate(PublicHomeView.class);
    Nav nav = find(Nav.class).single();
    return descendants(nav)
        .filter(HasText.class::isInstance)
        .map(c -> ((HasText) c).getText())
        .filter(text -> text != null && !text.isBlank())
        .toList();
  }

  private static Stream<Component> descendants(Component root) {
    return Stream.concat(Stream.of(root),
        root.getChildren().flatMap(MainLayoutBrowserlessTest::descendants));
  }

  private static void signIn(AuthorizationRole... roles) {
    EnumSet<AuthorizationRole> set = EnumSet.noneOf(AuthorizationRole.class);
    set.addAll(List.of(roles));
    SubjectStores.subjectStore().setCurrentSubject(new AppUser(11L, "Bob", set), AppUser.class);
  }
}
