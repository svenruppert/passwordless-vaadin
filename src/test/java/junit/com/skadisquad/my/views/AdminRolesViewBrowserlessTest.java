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
import com.skadisquad.my.security.model.UserDirectoryProvider;
import com.skadisquad.my.security.roles.AuthorizationRole;
import com.skadisquad.my.views.AdminRolesView;
import eu.jsentinel.jcustos.authorization.api.SubjectStores;
import com.vaadin.browserless.BrowserlessTest;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import junit.com.skadisquad.my.TestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.stream.Collectors;

import static junit.com.skadisquad.my.CodePointPasswords.EIGHT_EMOJI;
import static junit.com.skadisquad.my.CodePointPasswords.FIFTEEN_MIXED;
import static junit.com.skadisquad.my.CodePointPasswords.FOURTEEN_MIXED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("AdminRolesView — user grid + role-mutation toolbar")
class AdminRolesViewBrowserlessTest extends BrowserlessTest {

  @BeforeEach
  void seedAdmin() {
    TestSupport.seedAdminAndResetBootstrap();
    SubjectStores.subjectStore().setCurrentSubject(
        new AppUser(1L, "Admin",
            EnumSet.of(AuthorizationRole.ADMIN, AuthorizationRole.TEAM)),
        AppUser.class);
  }

  @Test
  @DisplayName("NAV constant is 'admin/roles'")
  void navConstant() {
    assertEquals("admin/roles", AdminRolesView.NAV);
  }

  @Test
  @DisplayName("heading 'Role administration' is rendered as H1")
  void headingPresent() {
    navigate(AdminRolesView.class);
    H1 heading = $view(H1.class).first();
    assertEquals("Role administration", heading.getText());
  }

  @Test
  @DisplayName("intro paragraph mentions the four audit-event types")
  void introMentionsAuditEvents() {
    navigate(AdminRolesView.class);
    Paragraph intro = $view(Paragraph.class).first();
    String text = intro.getText();
    assertTrue(text.contains("RoleAssigned"));
    assertTrue(text.contains("RoleRevoked"));
    assertTrue(text.contains("UserCreated"));
    assertTrue(text.contains("UserDeleted"));
  }

  @Test
  @DisplayName("toolbar contains a primary 'New user' button")
  void newUserButtonPresent() {
    navigate(AdminRolesView.class);
    List<String> btnTexts = $view(Button.class).all().stream()
        .map(Button::getText)
        .collect(Collectors.toList());
    assertTrue(btnTexts.contains("New user"),
        "AdminRolesView toolbar must include a 'New user' button");
  }

  @Test
  @DisplayName("'New user' refuses a 14-character password and gives a created user a random id")
  void createUserNeedsFifteenCharactersAndGetsRandomId() {
    navigate(AdminRolesView.class);
    long highestBefore = UserDirectoryProvider.directory().all()
        .mapToLong(AppUser::id).max().orElse(0L);

    createUser("tove", "Nordlicht-2027");
    assertFalse(UserDirectoryProvider.directory().hasUsername("tove"),
        "14 characters are one too few");

    createUser("tove", "Nordlicht-2027-Basislager");
    AppUser tove = UserDirectoryProvider.directory().all()
        .filter(user -> "tove".equals(user.name())).findFirst().orElseThrow();
    assertTrue(tove.id() > 0L);
    assertNotEquals(highestBefore + 1L, tove.id(), "no successor of the highest id");
  }

  @Test
  @DisplayName("'New user' counts code points: 14 are refused, exactly 15 are accepted")
  void createUserCountsCodePoints() {
    navigate(AdminRolesView.class);
    createUser("eira", EIGHT_EMOJI);
    createUser("eira", FOURTEEN_MIXED);
    assertFalse(UserDirectoryProvider.directory().hasUsername("eira"),
        "8 emoji and a 14-code-point mix are too short");
    createUser("eira", FIFTEEN_MIXED);
    assertTrue(UserDirectoryProvider.directory().hasUsername("eira"));
  }

  private void createUser(String username, String password) {
    test($view(Button.class).all().stream()
        .filter(button -> "New user".equals(button.getText())).findFirst().orElseThrow())
        .click();
    PasswordField passwordField = $(PasswordField.class).single();
    assertTrue(passwordField.getHelperText().contains("15"), passwordField.getHelperText());
    test($(TextField.class).all().stream()
        .filter(field -> "Username".equals(field.getLabel())).findFirst().orElseThrow())
        .setValue(username);
    test(passwordField).setValue(password);
    test($(Button.class).all().stream()
        .filter(button -> "Create".equals(button.getText())).findFirst().orElseThrow())
        .click();
    $(Dialog.class).all().forEach(Dialog::close);
  }

  @Test
  @DisplayName("Grid has five columns: Id, Name, Roles, Modify, Delete")
  void gridColumns() {
    navigate(AdminRolesView.class);
    Grid<?> grid = $view(Grid.class).first();
    assertNotNull(grid);
    assertEquals(5, grid.getColumns().size(),
        "exactly five columns are configured");
    assertEquals(50, grid.getPageSize(),
        "pageSize must be 50 — guards against numeric mutations");
  }
}
