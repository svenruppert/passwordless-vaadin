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

import com.skadisquad.my.domain.Contact;
import com.skadisquad.my.security.model.AppUser;
import com.skadisquad.my.security.model.UserDirectory;
import com.skadisquad.my.security.model.UserDirectoryProvider;
import com.skadisquad.my.security.roles.AuthorizationRole;
import com.skadisquad.my.security.services.PasswordPreflight;
import com.svenruppert.dependencies.core.logger.HasLogger;
import com.svenruppert.functional.result.Result;

import java.util.EnumSet;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Self-service sign-up for applicants. A new account gets the role
 * {@link AuthorizationRole#APPLICANT} only, its e-mail address becomes the
 * login name, and an empty draft application with the contact data is
 * created right away.
 */
public final class RegistrationService implements HasLogger {

  /** Same minimum as the bootstrap administrator's password policy. */
  public static final int MIN_PASSWORD_LENGTH = 12;
  public static final int MAX_NAME_LENGTH = 120;

  private static volatile RegistrationService shared;

  private final Supplier<UserDirectory> directory;
  private final Supplier<ApplicationService> applications;
  private final RegistrationRateLimiter rateLimiter;
  private final Predicate<String> passwordAcceptable;

  public RegistrationService(Supplier<UserDirectory> directory,
                             Supplier<ApplicationService> applications,
                             RegistrationRateLimiter rateLimiter,
                             Predicate<String> passwordAcceptable) {
    this.directory = Objects.requireNonNull(directory, "directory");
    this.applications = Objects.requireNonNull(applications, "applications");
    this.rateLimiter = Objects.requireNonNull(rateLimiter, "rateLimiter");
    this.passwordAcceptable = Objects.requireNonNull(passwordAcceptable, "passwordAcceptable");
  }

  /** The instance the views use: providers for directory and applications, HIBP preflight. */
  public static RegistrationService shared() {
    RegistrationService local = shared;
    if (local != null) {
      return local;
    }
    synchronized (RegistrationService.class) {
      if (shared == null) {
        shared = new RegistrationService(UserDirectoryProvider::directory,
            ApplicationServiceProvider::service,
            RegistrationRateLimiter.withDefaults(),
            PasswordPreflight::isAcceptable);
      }
      return shared;
    }
  }

  /** Replaces the shared instance (tests: fresh rate limiter per test). */
  public static void setShared(RegistrationService replacement) {
    shared = Objects.requireNonNull(replacement, "replacement");
  }

  /** Validates the request, creates the account and the draft application. */
  public Result<AppUser, RegistrationError> register(RegistrationRequest request,
                                                     String clientAddress) {
    Objects.requireNonNull(request, "request");
    String name = request.name() == null ? "" : request.name().strip();
    String email = LoginNames.normalize(request.email() == null ? "" : request.email().strip());
    String password = request.password() == null ? "" : request.password();

    if (name.isEmpty() || name.length() > MAX_NAME_LENGTH) {
      return Result.failure(RegistrationError.NAME_REQUIRED);
    }
    if (!Contact.isPlausibleEmail(email)) {
      return Result.failure(RegistrationError.EMAIL_INVALID);
    }
    if (password.length() < MIN_PASSWORD_LENGTH) {
      return Result.failure(RegistrationError.PASSWORD_TOO_SHORT);
    }
    if (!password.equals(request.passwordRepeat())) {
      return Result.failure(RegistrationError.PASSWORD_MISMATCH);
    }
    if (!request.privacyNoticeAccepted()) {
      return Result.failure(RegistrationError.CONSENT_REQUIRED);
    }
    if (!rateLimiter.tryAcquire(clientAddress)) {
      logger().warn("Registration rate limit reached for a client address");
      return Result.failure(RegistrationError.RATE_LIMITED);
    }
    if (!passwordAcceptable.test(password)) {
      return Result.failure(RegistrationError.PASSWORD_COMPROMISED);
    }
    return createAccount(name, email, password);
  }

  private synchronized Result<AppUser, RegistrationError> createAccount(
      String name, String email, String password) {
    UserDirectory users = directory.get();
    if (users.hasUsername(email)) {
      return Result.failure(RegistrationError.EMAIL_TAKEN);
    }
    long id = users.all().mapToLong(AppUser::id).max().orElse(0L) + 1L;
    AppUser user = new AppUser(id, name, EnumSet.of(AuthorizationRole.APPLICANT));
    users.addUser(email, password, user);
    applications.get().openOrCreate(id, name, email);
    logger().info("Registered applicant account {}", id);
    return Result.success(user);
  }
}
