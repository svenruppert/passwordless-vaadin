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
import com.skadisquad.my.service.ApplicationError;
import com.skadisquad.my.service.ApplicationService;
import com.skadisquad.my.service.InMemoryApplicationRepository;
import com.skadisquad.my.service.TeamFilter;
import junit.com.skadisquad.my.ApplicationSamples;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("ApplicationService — draft, submit, withdraw, delete, team review")
class ApplicationServiceTest {

  private static final Instant T0 = Instant.parse("2026-12-15T10:00:00Z");

  private ApplicationService service;

  @BeforeEach
  void setUp() {
    service = new ApplicationService(new InMemoryApplicationRepository(),
        Clock.fixed(T0, ZoneOffset.UTC));
  }

  @Test
  @DisplayName("openOrCreate creates one draft with prefilled contact and returns it again")
  void openOrCreate() {
    Application first = service.openOrCreate(7L, "Finn", "finn@example.org");
    assertEquals(ApplicationStatus.DRAFT, first.status());
    assertEquals("Finn", first.content().contact().name());
    assertEquals("finn@example.org", first.content().contact().email());
    assertEquals(T0, first.createdAt());

    Application again = service.openOrCreate(7L, "Other", "other@example.org");
    assertEquals(first, again, "an existing application is never replaced");
  }

  @Test
  @DisplayName("saveDraft stores the content; unknown accounts fail with NOT_FOUND")
  void saveDraft() {
    service.openOrCreate(7L, "Finn", "finn@example.org");
    ApplicationContent content = ApplicationSamples.complete("Finn", "finn@example.org");
    Application saved = service.saveDraft(7L, content).getOrThrow();
    assertEquals(content, saved.content());
    assertEquals(content, service.findOwn(7L).orElseThrow().content());

    assertEquals(ApplicationError.NOT_FOUND,
        service.saveDraft(99L, content).fold(a -> null, e -> e));
  }

  @Test
  @DisplayName("submit refuses an incomplete form but keeps what was written")
  void submitIncomplete() {
    service.openOrCreate(7L, "Finn", "finn@example.org");
    ApplicationContent partial = ApplicationContent.startingWith("Finn", "finn@example.org");
    assertEquals(ApplicationError.INCOMPLETE,
        service.submit(7L, partial).fold(a -> null, e -> e));
    Application stored = service.findOwn(7L).orElseThrow();
    assertEquals(ApplicationStatus.DRAFT, stored.status());
    assertEquals(partial, stored.content());
  }

  @Test
  @DisplayName("submit a complete form; afterwards it can no longer be edited")
  void submitComplete() {
    service.openOrCreate(7L, "Finn", "finn@example.org");
    Application submitted = service.submit(7L,
        ApplicationSamples.complete("Finn", "finn@example.org")).getOrThrow();
    assertEquals(ApplicationStatus.SUBMITTED, submitted.status());
    assertEquals(T0, submitted.submittedAt());

    assertEquals(ApplicationError.NOT_EDITABLE,
        service.saveDraft(7L, ApplicationContent.EMPTY).fold(a -> null, e -> e));
    assertEquals(ApplicationError.NOT_EDITABLE,
        service.submit(7L, ApplicationContent.EMPTY).fold(a -> null, e -> e));
  }

  @Test
  @DisplayName("withdraw returns a submitted or reviewed application to draft, not a decided one")
  void withdraw() {
    submitted(7L);
    Application withdrawn = service.withdraw(7L).getOrThrow();
    assertEquals(ApplicationStatus.DRAFT, withdrawn.status());
    assertNull(withdrawn.submittedAt());
    assertEquals(ApplicationError.INVALID_TRANSITION,
        service.withdraw(7L).fold(a -> null, e -> e), "a draft cannot be withdrawn");

    submitted(8L);
    service.startReview(8L).getOrThrow();
    assertEquals(ApplicationStatus.DRAFT, service.withdraw(8L).getOrThrow().status());

    submitted(9L);
    service.decide(9L, ApplicationStatus.ACCEPTED, "").getOrThrow();
    assertEquals(ApplicationError.INVALID_TRANSITION,
        service.withdraw(9L).fold(a -> null, e -> e));
  }

  @Test
  @DisplayName("the team never sees drafts; the filter narrows by status")
  void teamSeesNoDrafts() {
    service.openOrCreate(1L, "Draft", "draft@example.org");
    submitted(2L);
    submitted(3L);
    service.startReview(3L).getOrThrow();

    List<Long> all = service.forTeam(TeamFilter.ALL).stream().map(Application::ownerId).toList();
    assertEquals(2, all.size());
    assertFalse(all.contains(1L));
    assertTrue(service.findForTeam(1L).isEmpty(), "a draft is not found for the team");
    assertEquals(List.of(3L), service.forTeam(TeamFilter.IN_REVIEW).stream()
        .map(Application::ownerId).toList());
    assertEquals(List.of(2L), service.forTeam(TeamFilter.SUBMITTED).stream()
        .map(Application::ownerId).toList());
  }

  @Test
  @DisplayName("review and decision: note travels with the decision, drafts cannot be decided")
  void reviewAndDecide() {
    submitted(2L);
    assertEquals(ApplicationStatus.IN_REVIEW, service.startReview(2L).getOrThrow().status());
    Application accepted = service.decide(2L, ApplicationStatus.ACCEPTED, "  See you in Lapland!  ")
        .getOrThrow();
    assertEquals(ApplicationStatus.ACCEPTED, accepted.status());
    assertEquals("See you in Lapland!", accepted.decisionNote());
    assertNotNull(accepted.decidedAt());
    assertEquals(ApplicationStatus.ACCEPTED, service.forTeam(TeamFilter.ACCEPTED).getFirst().status());

    assertEquals(ApplicationError.INVALID_TRANSITION,
        service.decide(2L, ApplicationStatus.SUBMITTED, "").fold(a -> null, e -> e));

    service.openOrCreate(5L, "Draft", "d@example.org");
    assertEquals(ApplicationError.NOT_FOUND,
        service.decide(5L, ApplicationStatus.REJECTED, "").fold(a -> null, e -> e));
    assertEquals(ApplicationError.INVALID_TRANSITION,
        service.startReview(5L).fold(a -> null, e -> e));
  }

  @Test
  @DisplayName("deleteOwn removes the application")
  void deleteOwn() {
    submitted(2L);
    assertTrue(service.deleteOwn(2L));
    assertTrue(service.findOwn(2L).isEmpty());
    assertFalse(service.deleteOwn(2L));
  }

  private void submitted(long owner) {
    service.openOrCreate(owner, "A" + owner, "a" + owner + "@example.org");
    service.submit(owner, ApplicationSamples.complete("A" + owner, "a" + owner + "@example.org"))
        .getOrThrow();
  }
}
