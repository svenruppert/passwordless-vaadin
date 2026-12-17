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
package com.skadisquad.my.service;

import com.skadisquad.my.security.model.AppUser;
import com.skadisquad.my.security.roles.AuthorizationRole;
import com.svenruppert.dependencies.core.logger.HasLogger;
import com.svenruppert.functional.result.Result;
import eu.jsentinel.jcustos.authorization.api.SubjectStores;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Defense in depth: the services check the signed-in subject themselves
 * instead of relying on the route restriction ({@code @VisibleFor}) alone.
 * A view that forgets its annotation, or a call from a dialog that outlives
 * a role change, still cannot reach data it must not see.
 */
public final class AccessGuard implements HasLogger {

  private final Supplier<Optional<AppUser>> currentSubject;

  public AccessGuard(Supplier<Optional<AppUser>> currentSubject) {
    this.currentSubject = Objects.requireNonNull(currentSubject, "currentSubject");
  }

  /** The subject jCustos keeps for the current session. */
  public static AccessGuard signedInSubject() {
    return new AccessGuard(() -> SubjectStores.subjectStore().currentSubject(AppUser.class));
  }

  /** The signed-in caller, provided they hold the role; otherwise FORBIDDEN. */
  public Result<AppUser, ApplicationError> require(AuthorizationRole role, String operation) {
    Optional<AppUser> caller = currentSubject.get();
    if (caller.isPresent() && caller.get().roles().contains(role)) {
      return Result.success(caller.get());
    }
    logger().warn("Denied {}: {} lacks role {}", operation,
        caller.map(user -> "account " + user.id()).orElse("anonymous caller"), role);
    return Result.failure(ApplicationError.FORBIDDEN);
  }
}
