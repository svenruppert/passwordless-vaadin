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
import com.skadisquad.my.domain.ApplicationContent;
import com.skadisquad.my.domain.ApplicationStatus;
import com.skadisquad.my.security.model.AppUser;
import com.skadisquad.my.security.roles.AuthorizationRole;
import com.skadisquad.my.service.AccessGuard;
import com.skadisquad.my.service.ApplicationError;
import com.skadisquad.my.service.ApplicationService;
import com.skadisquad.my.service.InMemoryApplicationRepository;
import com.skadisquad.my.service.TeamFilter;
import com.svenruppert.functional.result.Result;
import junit.com.skadisquad.my.ApplicationSamples;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("ApplicationService — draft, submit, withdraw, delete, team review, access guard")
class ApplicationServiceTest {

  private static final Instant T0 = Instant.parse("2026-12-15T10:00:00Z");
  private static final AppUser TEAM_MEMBER =
      new AppUser(100L, "Team", Set.of(AuthorizationRole.TEAM));

  /** The signed-in subject the guard sees; a plain holder, no mock. */
  private final AtomicReference<AppUser> subject = new AtomicReference<>();
  private ApplicationService service;

  @BeforeEach
  void setUp() {
    service = new ApplicationService(new InMemoryApplicationRepository(),
        Clock.fixed(T0, ZoneOffset.UTC), new AccessGuard(() -> Optional.ofNullable(subject.get())));
  }

  @Test
  @DisplayName("openOrCreate creates one draft with prefilled contact and returns it again")
  void openOrCreate() {
    signIn(applicant(7L, "Finn"));
    Application first = service.openOrCreate("finn@example.org").getOrThrow();
    assertEquals(ApplicationStatus.DRAFT, first.status());
    assertEquals(7L, first.ownerId());
    assertEquals("Finn", first.content().contact().name());
    assertEquals("finn@example.org", first.content().contact().email());
    assertEquals(T0, first.createdAt());

    Application again = service.openOrCreate("other@example.org").getOrThrow();
    assertEquals(first, again, "an existing application is never replaced");
  }

  @Test
  @DisplayName("saveDraft stores the content; without an application it fails with NOT_FOUND")
  void saveDraft() {
    signIn(applicant(7L, "Finn"));
    service.openOrCreate("finn@example.org").getOrThrow();
    ApplicationContent content = ApplicationSamples.complete("Finn", "finn@example.org");
    Application saved = service.saveDraft(content).getOrThrow();
    assertEquals(content, saved.content());
    assertEquals(content, service.findOwn().getOrThrow().content());

    signIn(applicant(99L, "Nobody"));
    assertEquals(ApplicationError.NOT_FOUND, error(service.saveDraft(content)));
  }

  @Test
  @DisplayName("submit refuses an incomplete form but keeps what was written")
  void submitIncomplete() {
    signIn(applicant(7L, "Finn"));
    service.openOrCreate("finn@example.org").getOrThrow();
    ApplicationContent partial = ApplicationContent.startingWith("Finn", "finn@example.org");
    assertEquals(ApplicationError.INCOMPLETE, error(service.submit(partial)));
    Application stored = service.findOwn().getOrThrow();
    assertEquals(ApplicationStatus.DRAFT, stored.status());
    assertEquals(partial, stored.content());
  }

  @Test
  @DisplayName("submit a complete form; afterwards it can no longer be edited")
  void submitComplete() {
    signIn(applicant(7L, "Finn"));
    service.openOrCreate("finn@example.org").getOrThrow();
    Application submitted = service.submit(
        ApplicationSamples.complete("Finn", "finn@example.org")).getOrThrow();
    assertEquals(ApplicationStatus.SUBMITTED, submitted.status());
    assertEquals(T0, submitted.submittedAt());

    assertEquals(ApplicationError.NOT_EDITABLE, error(service.saveDraft(ApplicationContent.EMPTY)));
    assertEquals(ApplicationError.NOT_EDITABLE, error(service.submit(ApplicationContent.EMPTY)));
  }

  @Test
  @DisplayName("withdraw returns a submitted or reviewed application to draft, not a decided one")
  void withdraw() {
    submitted(7L);
    Application withdrawn = service.withdraw().getOrThrow();
    assertEquals(ApplicationStatus.DRAFT, withdrawn.status());
    assertNull(withdrawn.submittedAt());
    assertEquals(ApplicationError.INVALID_TRANSITION, error(service.withdraw()),
        "a draft cannot be withdrawn");

    submitted(8L);
    signIn(TEAM_MEMBER);
    service.startReview(8L).getOrThrow();
    signIn(applicant(8L, "A8"));
    assertEquals(ApplicationStatus.DRAFT, service.withdraw().getOrThrow().status());

    submitted(9L);
    signIn(TEAM_MEMBER);
    service.decide(9L, ApplicationStatus.ACCEPTED, "").getOrThrow();
    signIn(applicant(9L, "A9"));
    assertEquals(ApplicationError.INVALID_TRANSITION, error(service.withdraw()));
  }

  @Test
  @DisplayName("the team never sees drafts; the filter narrows by status")
  void teamSeesNoDrafts() {
    signIn(applicant(1L, "Draft"));
    service.openOrCreate("draft@example.org").getOrThrow();
    submitted(2L);
    submitted(3L);

    signIn(TEAM_MEMBER);
    service.startReview(3L).getOrThrow();
    List<Long> all = owners(service.forTeam(TeamFilter.ALL));
    assertEquals(2, all.size());
    assertFalse(all.contains(1L));
    assertEquals(ApplicationError.NOT_FOUND, error(service.findForTeam(1L)),
        "a draft is not found for the team");
    assertEquals(List.of(3L), owners(service.forTeam(TeamFilter.IN_REVIEW)));
    assertEquals(List.of(2L), owners(service.forTeam(TeamFilter.SUBMITTED)));
  }

  @Test
  @DisplayName("review and decision: note travels with the decision, drafts cannot be decided")
  void reviewAndDecide() {
    submitted(2L);
    signIn(TEAM_MEMBER);
    assertEquals(ApplicationStatus.IN_REVIEW, service.startReview(2L).getOrThrow().status());
    Application accepted = service.decide(2L, ApplicationStatus.ACCEPTED, "  See you in Lapland!  ")
        .getOrThrow();
    assertEquals(ApplicationStatus.ACCEPTED, accepted.status());
    assertEquals("See you in Lapland!", accepted.decisionNote());
    assertNotNull(accepted.decidedAt());
    assertEquals(ApplicationStatus.ACCEPTED,
        service.forTeam(TeamFilter.ACCEPTED).getOrThrow().getFirst().status());

    assertEquals(ApplicationError.INVALID_TRANSITION,
        error(service.decide(2L, ApplicationStatus.SUBMITTED, "")));

    signIn(applicant(5L, "Draft"));
    service.openOrCreate("d@example.org").getOrThrow();
    signIn(TEAM_MEMBER);
    assertEquals(ApplicationError.NOT_FOUND,
        error(service.decide(5L, ApplicationStatus.REJECTED, "")));
    assertEquals(ApplicationError.INVALID_TRANSITION, error(service.startReview(5L)));
  }

  @Test
  @DisplayName("deleteOwn removes the caller's application")
  void deleteOwn() {
    submitted(2L);
    assertTrue(service.deleteOwn().getOrThrow());
    assertEquals(ApplicationError.NOT_FOUND, error(service.findOwn()));
    assertFalse(service.deleteOwn().getOrThrow());
  }

  @Test
  @DisplayName("guard: an applicant is refused every team operation, nothing changes")
  void applicantCannotUseTeamOperations() {
    submitted(2L);
    signIn(applicant(3L, "Curious"));

    assertEquals(ApplicationError.FORBIDDEN, error(service.forTeam(TeamFilter.ALL)));
    assertEquals(ApplicationError.FORBIDDEN, error(service.findForTeam(2L)));
    assertEquals(ApplicationError.FORBIDDEN, error(service.startReview(2L)));
    assertEquals(ApplicationError.FORBIDDEN,
        error(service.decide(2L, ApplicationStatus.ACCEPTED, "self-approved")));

    signIn(TEAM_MEMBER);
    Application untouched = service.findForTeam(2L).getOrThrow();
    assertEquals(ApplicationStatus.SUBMITTED, untouched.status());
    assertEquals("", untouched.decisionNote());
  }

  @Test
  @DisplayName("guard: an applicant reaches only the own application, never another owner's")
  void applicantCannotTouchAnotherOwnersApplication() {
    signIn(applicant(7L, "Finn"));
    service.openOrCreate("finn@example.org").getOrThrow();
    ApplicationContent finns = ApplicationSamples.complete("Finn", "finn@example.org");
    service.saveDraft(finns).getOrThrow();

    signIn(applicant(8L, "Tove"));
    assertEquals(ApplicationError.NOT_FOUND, error(service.findOwn()),
        "Tove sees no application, in particular not Finn's");
    assertEquals(ApplicationError.NOT_FOUND, error(service.saveDraft(ApplicationContent.EMPTY)));
    assertEquals(ApplicationError.NOT_FOUND, error(service.withdraw()));
    assertFalse(service.deleteOwn().getOrThrow());
    assertEquals(ApplicationError.FORBIDDEN, error(service.findForTeam(7L)));

    signIn(applicant(7L, "Finn"));
    assertEquals(finns, service.findOwn().getOrThrow().content(), "Finn's draft is unchanged");
  }

  @Test
  @DisplayName("guard: anonymous callers and team members without APPLICANT get no applicant access")
  void anonymousAndTeamAreRefusedApplicantOperations() {
    assertEquals(ApplicationError.FORBIDDEN, error(service.openOrCreate("x@example.org")));
    assertEquals(ApplicationError.FORBIDDEN, error(service.forTeam(TeamFilter.ALL)));

    signIn(TEAM_MEMBER);
    assertEquals(ApplicationError.FORBIDDEN, error(service.openOrCreate("team@example.org")));
    assertEquals(ApplicationError.FORBIDDEN, error(service.saveDraft(ApplicationContent.EMPTY)));
    assertEquals(ApplicationError.FORBIDDEN, error(service.deleteOwn()));
  }

  private void submitted(long owner) {
    signIn(applicant(owner, "A" + owner));
    service.openOrCreate("a" + owner + "@example.org").getOrThrow();
    service.submit(ApplicationSamples.complete("A" + owner, "a" + owner + "@example.org"))
        .getOrThrow();
  }

  private void signIn(AppUser user) {
    subject.set(user);
  }

  private static AppUser applicant(long id, String name) {
    return new AppUser(id, name, Set.of(AuthorizationRole.APPLICANT));
  }

  private static List<Long> owners(Result<List<Application>, ApplicationError> result) {
    return result.getOrThrow().stream().map(Application::ownerId).toList();
  }

  private static ApplicationError error(Result<?, ApplicationError> result) {
    return result.fold(value -> null, failure -> failure);
  }
}
