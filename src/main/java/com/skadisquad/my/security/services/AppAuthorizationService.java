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

package com.skadisquad.my.security.services;

import com.skadisquad.my.security.model.AppUser;
import com.skadisquad.my.security.roles.AuthorizationRole;
import eu.jsentinel.jcustos.authorization.api.AuthorizationService;
import eu.jsentinel.jcustos.authorization.api.permissions.HasPermissions;
import eu.jsentinel.jcustos.authorization.api.permissions.PermissionName;
import eu.jsentinel.jcustos.authorization.api.permissions.RolePermissionMapping;
import eu.jsentinel.jcustos.authorization.api.permissions.RolePermissionResolver;
import eu.jsentinel.jcustos.authorization.api.permissions.StaticRolePermissionMapping;
import eu.jsentinel.jcustos.authorization.api.roles.HasRoles;
import eu.jsentinel.jcustos.authorization.api.roles.RoleName;
import eu.jsentinel.jcustos.autoservice.api.JCustosAutoService;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static com.skadisquad.my.security.permissions.AppPermission.ADMIN_ROLES;
import static com.skadisquad.my.security.permissions.AppPermission.ADMIN_SESSIONS;
import static com.skadisquad.my.security.permissions.AppPermission.APPLICATION_OWN;
import static com.skadisquad.my.security.permissions.AppPermission.APP_VIEW;
import static com.skadisquad.my.security.permissions.AppPermission.AUDIT_READ;
import static com.skadisquad.my.security.permissions.AppPermission.TEAM_VIEW;

/**
 * Role → permission table. SPI-registered via
 * {@link JCustosAutoService @JCustosAutoService}.
 *
 * <ul>
 *   <li>ADMIN: app:view, team:view and every admin permission</li>
 *   <li>TEAM: app:view, team:view</li>
 *   <li>APPLICANT: app:view, application:own</li>
 * </ul>
 */
@JCustosAutoService(AuthorizationService.class)
public class AppAuthorizationService
    implements AuthorizationService<AppUser> {

  private static final RolePermissionMapping ROLE_PERMISSIONS = StaticRolePermissionMapping.builder()
      .put(roleName(AuthorizationRole.ADMIN), Set.of(
          APP_VIEW.permissionName(),
          TEAM_VIEW.permissionName(),
          AUDIT_READ.permissionName(),
          ADMIN_SESSIONS.permissionName(),
          ADMIN_ROLES.permissionName()))
      .put(roleName(AuthorizationRole.TEAM), Set.of(
          APP_VIEW.permissionName(),
          TEAM_VIEW.permissionName()))
      .put(roleName(AuthorizationRole.APPLICANT), Set.of(
          APP_VIEW.permissionName(),
          APPLICATION_OWN.permissionName()))
      .build();

  @Override
  public HasRoles rolesFor(AppUser subject) {
    Objects.requireNonNull(subject);
    List<RoleName> roles = subject.roles().stream()
        .map(AppAuthorizationService::roleName)
        .toList();
    return () -> roles;
  }

  @Override
  public HasPermissions permissionsFor(AppUser subject) {
    Objects.requireNonNull(subject);
    Set<RoleName> roles = subject.roles().stream()
        .map(AppAuthorizationService::roleName)
        .collect(Collectors.toSet());
    Set<PermissionName> permissions =
        RolePermissionResolver.permissionsForRoles(roles, ROLE_PERMISSIONS);
    return () -> List.copyOf(permissions);
  }

  private static RoleName roleName(AuthorizationRole role) {
    return new RoleName(role.name());
  }
}
