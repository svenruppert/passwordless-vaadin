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

package junit.com.skadisquad.my.security.services;

import com.skadisquad.my.security.model.AppUser;
import com.skadisquad.my.security.roles.AuthorizationRole;
import com.skadisquad.my.security.services.AppAuthorizationService;
import eu.jsentinel.jcustos.authorization.api.permissions.PermissionName;
import eu.jsentinel.jcustos.authorization.api.roles.RoleName;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("AppAuthorizationService — role → permission mapping")
class AppAuthorizationServiceTest {

  private final AppAuthorizationService service = new AppAuthorizationService();

  // ── permissionsFor ─────────────────────────────────────────────

  @Test
  @DisplayName("ADMIN+TEAM subject gets the admin set plus team:view")
  void adminAndTeamGetsAdminSet() {
    AppUser admin = new AppUser(1L, "admin",
        EnumSet.of(AuthorizationRole.ADMIN, AuthorizationRole.TEAM));

    Set<String> perms = service.permissionsFor(admin).permissionNames().stream()
        .map(PermissionName::value)
        .collect(Collectors.toSet());

    assertEquals(
        Set.of("app:view", "team:view", "audit:read", "admin:sessions", "admin:roles"),
        perms);
  }

  @Test
  @DisplayName("APPLICANT-only subject gets app:view + application:own")
  void applicantGetsOwnApplication() {
    AppUser user = new AppUser(2L, "applicant", EnumSet.of(AuthorizationRole.APPLICANT));

    Set<String> perms = service.permissionsFor(user).permissionNames().stream()
        .map(PermissionName::value)
        .collect(Collectors.toSet());

    assertEquals(Set.of("app:view", "application:own"), perms);
  }

  @Test
  @DisplayName("TEAM-only subject gets app:view + team:view, no admin permission")
  void teamGetsTeamView() {
    AppUser member = new AppUser(7L, "member", EnumSet.of(AuthorizationRole.TEAM));

    Set<String> perms = service.permissionsFor(member).permissionNames().stream()
        .map(PermissionName::value)
        .collect(Collectors.toSet());

    assertEquals(Set.of("app:view", "team:view"), perms);
  }

  @Test
  @DisplayName("ADMIN-only still gets the full admin set — ADMIN's set is complete on its own")
  void adminAloneGetsFullSet() {
    AppUser admin = new AppUser(3L, "admin-only",
        EnumSet.of(AuthorizationRole.ADMIN));

    Set<String> perms = service.permissionsFor(admin).permissionNames().stream()
        .map(PermissionName::value)
        .collect(Collectors.toSet());

    assertEquals(
        Set.of("app:view", "team:view", "audit:read", "admin:sessions", "admin:roles"),
        perms);
  }

  @Test
  @DisplayName("subject without roles gets empty permissions")
  void rolelessSubjectGetsNothing() {
    AppUser nobody = new AppUser(4L, "nobody",
        EnumSet.noneOf(AuthorizationRole.class));

    assertTrue(service.permissionsFor(nobody).permissionNames().isEmpty());
  }

  // ── rolesFor ────────────────────────────────────────────────────

  @Test
  @DisplayName("rolesFor mirrors the subject's role enum names exactly")
  void rolesForReturnsRoleNames() {
    AppUser admin = new AppUser(5L, "admin",
        EnumSet.of(AuthorizationRole.ADMIN, AuthorizationRole.TEAM));

    Set<String> names = admin.roles().stream()
        .map(Enum::name)
        .collect(Collectors.toSet());

    Set<String> reported = service.rolesFor(admin).roleNames().stream()
        .map(RoleName::value)
        .collect(Collectors.toSet());

    assertEquals(names, reported);
    assertEquals(Set.of("ADMIN", "TEAM"), reported);
  }

  @Test
  @DisplayName("rolesFor of a roleless subject is empty")
  void rolesForRolelessSubjectIsEmpty() {
    AppUser nobody = new AppUser(6L, "nobody",
        EnumSet.noneOf(AuthorizationRole.class));

    assertTrue(service.rolesFor(nobody).roleNames().isEmpty());
  }

  // ── null defence ───────────────────────────────────────────────

  @Test
  @DisplayName("null subject is rejected on both lookups")
  void nullSubjectThrows() {
    assertThrows(NullPointerException.class, () -> service.rolesFor(null));
    assertThrows(NullPointerException.class, () -> service.permissionsFor(null));
  }
}
