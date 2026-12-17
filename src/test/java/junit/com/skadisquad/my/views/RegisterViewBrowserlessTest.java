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
import com.skadisquad.my.service.ApplicationService;
import com.skadisquad.my.views.MyApplicationView;
import com.skadisquad.my.views.RegisterView;
import com.skadisquad.my.views.TeamView;
import com.vaadin.browserless.BrowserlessTest;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import eu.jsentinel.jcustos.authorization.api.SubjectStores;
import junit.com.skadisquad.my.TestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("RegisterView — applicant self-registration")
class RegisterViewBrowserlessTest extends BrowserlessTest {

  private static final String PASSWORD = "Nordlicht-2027-Basislager";

  private ApplicationService applications;

  @BeforeEach
  void setUp() {
    TestSupport.seedAdminAndResetBootstrap();
    applications = TestSupport.freshApplications();
    SubjectStores.subjectStore().deleteCurrentSubject(AppUser.class);
  }

  @Test
  @DisplayName("a complete registration creates an applicant, signs in and opens the application")
  void registersAndSignsIn() {
    navigate(RegisterView.class);
    fill("Finn Nordmann", "finn@example.org", PASSWORD, PASSWORD, true);
    test(findInView(Button.class).id(RegisterView.ID_SUBMIT)).click();

    assertInstanceOf(MyApplicationView.class, getCurrentView());
    AppUser user = SubjectStores.subjectStore().currentSubject(AppUser.class).orElseThrow();
    assertEquals(EnumSet.of(AuthorizationRole.APPLICANT), user.roles());
    assertTrue(UserDirectoryProvider.directory().hasUsername("finn@example.org"));
    Application draft = applications.findOwn().getOrThrow();
    assertEquals(ApplicationStatus.DRAFT, draft.status());
    assertEquals(user.id(), draft.ownerId());
    assertEquals("Finn Nordmann", draft.content().contact().name());
    assertEquals("finn@example.org", draft.content().contact().email());
  }

  @Test
  @DisplayName("mismatching passwords keep the visitor on the form, nothing is created")
  void mismatchStaysOnForm() {
    navigate(RegisterView.class);
    fill("Finn", "finn@example.org", PASSWORD, PASSWORD + "!", true);
    test(findInView(Button.class).id(RegisterView.ID_SUBMIT)).click();

    assertInstanceOf(RegisterView.class, getCurrentView());
    assertTrue(findInView(PasswordField.class).id(RegisterView.ID_PASSWORD_REPEAT).isInvalid());
    assertFalse(UserDirectoryProvider.directory().hasUsername("finn@example.org"));
  }

  @Test
  @DisplayName("a 14-character password is refused, the hint names 15 characters")
  void passwordNeedsFifteenCharacters() {
    navigate(RegisterView.class);
    PasswordField password = findInView(PasswordField.class).id(RegisterView.ID_PASSWORD);
    assertTrue(password.getHelperText().contains("15"), password.getHelperText());
    fill("Finn", "finn@example.org", "Nordlicht-2027", "Nordlicht-2027", true);
    test(findInView(Button.class).id(RegisterView.ID_SUBMIT)).click();

    assertInstanceOf(RegisterView.class, getCurrentView());
    assertTrue(password.isInvalid());
    assertFalse(UserDirectoryProvider.directory().hasUsername("finn@example.org"));
  }

  @Test
  @DisplayName("without consent no account is created")
  void consentRequired() {
    navigate(RegisterView.class);
    fill("Finn", "finn@example.org", PASSWORD, PASSWORD, false);
    test(findInView(Button.class).id(RegisterView.ID_SUBMIT)).click();

    assertTrue(findInView(Checkbox.class).id(RegisterView.ID_CONSENT).isInvalid());
    assertFalse(UserDirectoryProvider.directory().hasUsername("finn@example.org"));
  }

  @Test
  @DisplayName("a signed-in team member is sent to the team area instead")
  void signedInIsForwarded() {
    SubjectStores.subjectStore().setCurrentSubject(
        new AppUser(5L, "Tove", EnumSet.of(AuthorizationRole.TEAM)), AppUser.class);
    navigate(RegisterView.NAV, TeamView.class);
  }

  private void fill(String name, String email, String password, String repeat, boolean consent) {
    test(findInView(TextField.class).id(RegisterView.ID_NAME)).setValue(name);
    test(findInView(EmailField.class).id(RegisterView.ID_EMAIL)).setValue(email);
    test(findInView(PasswordField.class).id(RegisterView.ID_PASSWORD)).setValue(password);
    test(findInView(PasswordField.class).id(RegisterView.ID_PASSWORD_REPEAT)).setValue(repeat);
    if (consent) {
      test(findInView(Checkbox.class).id(RegisterView.ID_CONSENT)).click();
    }
  }
}
