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

import com.skadisquad.my.security.model.AppUser;
import com.skadisquad.my.security.model.Credentials;
import com.skadisquad.my.security.model.InMemoryUserDirectoryPersistence;
import com.skadisquad.my.security.model.PersistentUserDirectory;
import com.skadisquad.my.security.roles.AuthorizationRole;
import com.skadisquad.my.security.services.PasswordPreflight;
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
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static junit.com.skadisquad.my.CodePointPasswords.EIGHT_EMOJI;
import static junit.com.skadisquad.my.CodePointPasswords.FIFTEEN_MIXED;
import static junit.com.skadisquad.my.CodePointPasswords.FOURTEEN_MIXED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("RegistrationService — applicant self-registration")
class RegistrationServiceTest {

  private static final String PASSWORD = "Nordlicht-2027-Basislager";

  private PersistentUserDirectory directory;
  private RegistrationService registration;

  @BeforeEach
  void setUp() {
    directory = new PersistentUserDirectory(new InMemoryUserDirectoryPersistence(),
        BouncyCastleHashingServices.modern());
    registration = new RegistrationService(() -> directory,
        RegistrationRateLimiter.withDefaults(), PasswordPreflight::isAcceptable);
  }

  @Test
  @DisplayName("creates an APPLICANT-only account with the lower-cased e-mail as login name")
  void registers() {
    AppUser user = registration.register(
        new RegistrationRequest("  Finn Nordmann ", " Finn@Example.ORG ", PASSWORD, PASSWORD, true),
        "10.0.0.1").getOrThrow();

    assertEquals(EnumSet.of(AuthorizationRole.APPLICANT), user.roles());
    assertEquals("Finn Nordmann", user.name());
    assertTrue(directory.hasUsername("finn@example.org"), "login name is the lower-cased e-mail");
    assertTrue(directory.findByCredentials(
        new Credentials(LoginNames.normalize("FINN@example.org"), PASSWORD)).isPresent());
  }

  @Test
  @DisplayName("ids are random and positive, not the successor of the highest id")
  void idsAreRandom() {
    directory.addUser("admin", "abcdef-abcdef-1",
        new AppUser(1000L, "Admin", EnumSet.of(AuthorizationRole.ADMIN)));
    List<Long> ids = new ArrayList<>();
    for (int i = 1; i <= 5; i++) {
      ids.add(registration.register(request("a" + i + "@example.org"), "10.0.1." + i)
          .getOrThrow().id());
    }
    assertEquals(5, Set.copyOf(ids).size(), "all ids differ");
    assertTrue(ids.stream().allMatch(id -> id > 0L));
    assertFalse(ids.contains(1001L), "no successor of the admin id");
    for (int i = 1; i < ids.size(); i++) {
      assertNotEquals(ids.get(i - 1) + 1L, ids.get(i), "ids are not sequential: " + ids);
    }
  }

  @Test
  @DisplayName("deleting the newest account and registering again never yields its id")
  void deletedIdIsNotReused() {
    register("first@example.org").getOrThrow();
    for (int round = 1; round <= 3; round++) {
      String email = "newest" + round + "@example.org";
      AppUser newest = registration.register(request(email), "10.0.2." + round).getOrThrow();
      directory.deleteUser(newest.id());
      AppUser next = registration.register(request("again" + round + "@example.org"),
          "10.0.3." + round).getOrThrow();
      assertNotEquals(newest.id(), next.id());
    }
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
        new RegistrationRequest("A", "a@example.org", "passwordpassword", "passwordpassword",
            true), null)), "blocklisted passwords are rejected (local blocklist, length >= 15)");
    assertEquals(RegistrationError.PASSWORD_TOO_SHORT, error(registration.register(
        new RegistrationRequest("A", "a@example.org", "Nordlicht-2027", "Nordlicht-2027", true),
        null)), "14 characters are one too few (NIST SP 800-63B-4: at least 15)");
    assertEquals(0, directory.all().count());
  }

  @Test
  @DisplayName("the minimum counts code points: 8 emoji and a 14-code-point mix are too short")
  void minimumCountsCodePoints() {
    for (String tooShort : List.of(EIGHT_EMOJI, FOURTEEN_MIXED)) {
      assertEquals(RegistrationError.PASSWORD_TOO_SHORT, error(registration.register(
          new RegistrationRequest("A", "a@example.org", tooShort, tooShort, true), null)),
          tooShort.length() + " UTF-16 units");
    }
    assertEquals(0, directory.all().count());
    registration.register(new RegistrationRequest("A", "a@example.org", FIFTEEN_MIXED,
        FIFTEEN_MIXED, true), null).getOrThrow();
    assertTrue(directory.findByCredentials(new Credentials("a@example.org", FIFTEEN_MIXED))
        .isPresent(), "exactly 15 code points are enough");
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
    RegistrationService limited = new RegistrationService(() -> directory,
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
