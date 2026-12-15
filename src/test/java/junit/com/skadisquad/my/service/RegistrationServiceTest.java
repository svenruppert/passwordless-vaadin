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

package junit.com.skadisquad.my.service;

import com.skadisquad.my.domain.Application;
import com.skadisquad.my.domain.ApplicationStatus;
import com.skadisquad.my.security.model.AppUser;
import com.skadisquad.my.security.model.Credentials;
import com.skadisquad.my.security.model.InMemoryUserDirectoryPersistence;
import com.skadisquad.my.security.model.PersistentUserDirectory;
import com.skadisquad.my.security.roles.AuthorizationRole;
import com.skadisquad.my.security.services.PasswordPreflight;
import com.skadisquad.my.service.ApplicationService;
import com.skadisquad.my.service.InMemoryApplicationRepository;
import com.skadisquad.my.service.LoginNames;
import com.skadisquad.my.service.RegistrationError;
import com.skadisquad.my.service.RegistrationRateLimiter;
import com.skadisquad.my.service.RegistrationRequest;
import com.skadisquad.my.service.RegistrationService;
import com.svenruppert.functional.result.Result;
import eu.jsentinel.jcustos.credential.password.bouncycastle.BouncyCastleHashingServices;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.EnumSet;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("RegistrationService — applicant self-registration")
class RegistrationServiceTest {

  private static final String PASSWORD = "Nordlicht-2027-Basislager";

  private PersistentUserDirectory directory;
  private ApplicationService applications;
  private RegistrationService registration;

  @BeforeEach
  void setUp() {
    directory = new PersistentUserDirectory(new InMemoryUserDirectoryPersistence(),
        BouncyCastleHashingServices.modern());
    applications = new ApplicationService(new InMemoryApplicationRepository(), Clock.systemUTC());
    registration = new RegistrationService(() -> directory, () -> applications,
        RegistrationRateLimiter.withDefaults(), PasswordPreflight::isAcceptable);
  }

  @Test
  @DisplayName("creates an APPLICANT-only account, login by e-mail, and a prefilled draft")
  void registers() {
    AppUser user = registration.register(
        new RegistrationRequest("  Finn Nordmann ", " Finn@Example.ORG ", PASSWORD, PASSWORD, true),
        "10.0.0.1").getOrThrow();

    assertEquals(EnumSet.of(AuthorizationRole.APPLICANT), user.roles());
    assertEquals("Finn Nordmann", user.name());
    assertTrue(directory.hasUsername("finn@example.org"), "login name is the lower-cased e-mail");
    assertTrue(directory.findByCredentials(
        new Credentials(LoginNames.normalize("FINN@example.org"), PASSWORD)).isPresent());

    Application draft = applications.findOwn(user.id()).orElseThrow();
    assertEquals(ApplicationStatus.DRAFT, draft.status());
    assertEquals("Finn Nordmann", draft.content().contact().name());
    assertEquals("finn@example.org", draft.content().contact().email());
  }

  @Test
  @DisplayName("ids continue after existing accounts")
  void idsContinue() {
    directory.addUser("admin", "abcdef-abcdef-1",
        new AppUser(1000L, "Admin", EnumSet.of(AuthorizationRole.ADMIN)));
    AppUser user = register("a@example.org").getOrThrow();
    assertEquals(1001L, user.id());
  }

  @Test
  @DisplayName("a second registration with the same e-mail (any case) is refused")
  void duplicateEmail() {
    register("finn@example.org").getOrThrow();
    assertEquals(RegistrationError.EMAIL_TAKEN, error(register("FINN@example.org")));
    assertEquals(1, directory.all().count());
  }

  @Test
  @DisplayName("validation: name, e-mail, password length, repetition, consent, leaked password")
  void validation() {
    assertEquals(RegistrationError.NAME_REQUIRED, error(registration.register(
        new RegistrationRequest(" ", "a@example.org", PASSWORD, PASSWORD, true), null)));
    assertEquals(RegistrationError.EMAIL_INVALID, error(registration.register(
        new RegistrationRequest("A", "not-an-email", PASSWORD, PASSWORD, true), null)));
    assertEquals(RegistrationError.PASSWORD_TOO_SHORT, error(registration.register(
        new RegistrationRequest("A", "a@example.org", "short", "short", true), null)));
    assertEquals(RegistrationError.PASSWORD_MISMATCH, error(registration.register(
        new RegistrationRequest("A", "a@example.org", PASSWORD, PASSWORD + "x", true), null)));
    assertEquals(RegistrationError.CONSENT_REQUIRED, error(registration.register(
        new RegistrationRequest("A", "a@example.org", PASSWORD, PASSWORD, false), null)));
    assertEquals(RegistrationError.PASSWORD_COMPROMISED, error(registration.register(
        new RegistrationRequest("A", "a@example.org", "administrator", "administrator", true),
        null)), "blocklisted passwords are rejected (local blocklist, length >= 12 here)");
    assertEquals(0, directory.all().count());
  }

  @Test
  @DisplayName("rate limit per client address")
  void rateLimit() {
    AtomicReference<Instant> now = new AtomicReference<>(Instant.parse("2026-12-15T10:00:00Z"));
    Clock clock = new Clock() {
      @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
      @Override public Clock withZone(java.time.ZoneId zone) { return this; }
      @Override public Instant instant() { return now.get(); }
    };
    RegistrationService limited = new RegistrationService(() -> directory, () -> applications,
        new RegistrationRateLimiter(2, Duration.ofHours(1), clock), PasswordPreflight::isAcceptable);

    assertTrue(limited.register(request("a@example.org"), "10.0.0.1").isSuccess());
    assertTrue(limited.register(request("b@example.org"), "10.0.0.1").isSuccess());
    assertEquals(RegistrationError.RATE_LIMITED,
        error(limited.register(request("c@example.org"), "10.0.0.1")));
    assertTrue(limited.register(request("c@example.org"), "10.0.0.2").isSuccess(),
        "another address has its own budget");
    now.set(now.get().plus(Duration.ofMinutes(61)));
    assertTrue(limited.register(request("d@example.org"), "10.0.0.1").isSuccess(),
        "the window slides");
    assertFalse(directory.hasUsername("e@example.org"));
  }

  private Result<AppUser, RegistrationError> register(String email) {
    return registration.register(request(email), "10.0.0.1");
  }

  private static RegistrationRequest request(String email) {
    return new RegistrationRequest("Applicant", email, PASSWORD, PASSWORD, true);
  }

  private static RegistrationError error(Result<AppUser, RegistrationError> result) {
    return result.fold(user -> null, e -> e);
  }
}
