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

import com.skadisquad.my.domain.Application;
import com.skadisquad.my.domain.ApplicationContent;
import com.skadisquad.my.domain.ApplicationStatus;
import com.skadisquad.my.security.model.AppUser;
import com.svenruppert.dependencies.core.logger.HasLogger;
import com.svenruppert.functional.result.Result;

import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

import static com.skadisquad.my.security.roles.AuthorizationRole.APPLICANT;
import static com.skadisquad.my.security.roles.AuthorizationRole.TEAM;

/**
 * Use cases around applications — the applicant's draft, submit and
 * withdraw, and the team's review and decision. Views stay thin and call
 * this service; it enforces the status rules, the health-data invariant
 * ({@link ApplicationContent#normalized()}) and — through the
 * {@link AccessGuard} — who may do what: applicant operations always work
 * on the caller's own application, team operations need the TEAM role.
 */
public final class ApplicationService implements HasLogger {

  private static final Comparator<Application> NEWEST_SUBMISSION_FIRST =
      Comparator.comparing(Application::submittedAt,
          Comparator.nullsLast(Comparator.reverseOrder()));

  private final ApplicationRepository repository;
  private final Clock clock;
  private final AccessGuard guard;

  public ApplicationService(ApplicationRepository repository, Clock clock, AccessGuard guard) {
    this.repository = Objects.requireNonNull(repository, "repository");
    this.clock = Objects.requireNonNull(clock, "clock");
    this.guard = Objects.requireNonNull(guard, "guard");
  }

  // ── Applicant: always the caller's own application ─────────────

  /** The caller's own application, whatever its status. */
  public Result<Application, ApplicationError> findOwn() {
    return guard.require(APPLICANT, "findOwn")
        .flatMap(caller -> found(repository.findByOwner(caller.id())));
  }

  /**
   * The caller's application; a fresh draft (contact prefilled with the
   * account name and the given e-mail address) is created when there is none yet.
   */
  public synchronized Result<Application, ApplicationError> openOrCreate(String email) {
    return guard.require(APPLICANT, "openOrCreate")
        .map(caller -> repository.findByOwner(caller.id())
            .orElseGet(() -> createDraft(caller, email)));
  }

  /** Stores the content of the caller's draft. */
  public synchronized Result<Application, ApplicationError> saveDraft(ApplicationContent content) {
    return guard.require(APPLICANT, "saveDraft")
        .flatMap(caller -> saveDraftOf(caller.id(), content));
  }

  /** Stores the content and submits it, provided it is complete. */
  public synchronized Result<Application, ApplicationError> submit(ApplicationContent content) {
    Objects.requireNonNull(content, "content");
    return guard.require(APPLICANT, "submit")
        .flatMap(caller -> saveDraftOf(caller.id(), content))
        .flatMap(this::submitDraft);
  }

  /** Takes a submitted application back; it becomes an editable draft again. */
  public synchronized Result<Application, ApplicationError> withdraw() {
    return guard.require(APPLICANT, "withdraw")
        .flatMap(caller -> transition(caller.id(), ApplicationStatus::withdrawable,
            ApplicationStatus.DRAFT));
  }

  /** Removes the caller's application for good; {@code false} if there was none. */
  public synchronized Result<Boolean, ApplicationError> deleteOwn() {
    return guard.require(APPLICANT, "deleteOwn").map(caller -> {
      boolean deleted = repository.deleteByOwner(caller.id());
      if (deleted) {
        logger().info("Application of account {} deleted", caller.id());
      }
      return deleted;
    });
  }

  // ── Team: role TEAM ────────────────────────────────────────────

  /** Applications the team may see (never drafts), newest submission first. */
  public Result<List<Application>, ApplicationError> forTeam(TeamFilter filter) {
    TeamFilter effective = filter == null ? TeamFilter.ALL : filter;
    return guard.require(TEAM, "forTeam").map(caller -> repository.findAll().stream()
        .filter(application -> effective.matches(application.status()))
        .sorted(NEWEST_SUBMISSION_FIRST)
        .toList());
  }

  /** One application as the team sees it; drafts are reported as not found. */
  public Result<Application, ApplicationError> findForTeam(long ownerId) {
    return guard.require(TEAM, "findForTeam")
        .flatMap(caller -> found(visibleToTeam(ownerId)));
  }

  /** Marks a submitted (or already decided) application as under review. */
  public synchronized Result<Application, ApplicationError> startReview(long ownerId) {
    return guard.require(TEAM, "startReview")
        .flatMap(caller -> transition(ownerId,
            status -> status == ApplicationStatus.SUBMITTED || status.decided(),
            ApplicationStatus.IN_REVIEW));
  }

  /** Accepts or rejects; the note is shown to the applicant. */
  public synchronized Result<Application, ApplicationError> decide(
      long ownerId, ApplicationStatus decision, String note) {
    return guard.require(TEAM, "decide").flatMap(caller -> {
      if (decision == null || !decision.decided()) {
        return Result.failure(ApplicationError.INVALID_TRANSITION);
      }
      return found(visibleToTeam(ownerId)).map(current -> {
        Application decided = current.withDecision(decision,
            note == null ? "" : note.strip(), now());
        repository.save(decided);
        logger().info("Application of account {} decided by account {}: {}",
            ownerId, caller.id(), decision);
        return decided;
      });
    });
  }

  // ── Internal ───────────────────────────────────────────────────

  private Application createDraft(AppUser caller, String email) {
    Application draft = Application.draft(caller.id(),
        ApplicationContent.startingWith(caller.name(), email == null ? "" : email), now());
    repository.save(draft);
    logger().info("Created draft application for account {}", caller.id());
    return draft;
  }

  private Result<Application, ApplicationError> saveDraftOf(
      long ownerId, ApplicationContent content) {
    return found(repository.findByOwner(ownerId)).flatMap(current -> {
      if (!current.status().editableByApplicant()) {
        return Result.failure(ApplicationError.NOT_EDITABLE);
      }
      Application saved = current.withContent(content, now());
      repository.save(saved);
      return Result.success(saved);
    });
  }

  private Result<Application, ApplicationError> submitDraft(Application draft) {
    if (!draft.content().isSubmittable()) {
      return Result.failure(ApplicationError.INCOMPLETE);
    }
    Application submitted = draft.withStatus(ApplicationStatus.SUBMITTED, now());
    repository.save(submitted);
    logger().info("Application of account {} submitted", draft.ownerId());
    return Result.success(submitted);
  }

  private Optional<Application> visibleToTeam(long ownerId) {
    return repository.findByOwner(ownerId)
        .filter(application -> application.status().visibleToTeam());
  }

  private Result<Application, ApplicationError> transition(
      long ownerId, Predicate<ApplicationStatus> allowedFrom, ApplicationStatus target) {
    return found(repository.findByOwner(ownerId)).flatMap(current -> {
      if (!allowedFrom.test(current.status())) {
        return Result.failure(ApplicationError.INVALID_TRANSITION);
      }
      Application next = current.withStatus(target, now());
      repository.save(next);
      logger().info("Application of account {}: {} -> {}", ownerId, current.status(), target);
      return Result.success(next);
    });
  }

  private static Result<Application, ApplicationError> found(Optional<Application> application) {
    return application
        .<Result<Application, ApplicationError>>map(Result::success)
        .orElseGet(() -> Result.failure(ApplicationError.NOT_FOUND));
  }

  private Instant now() {
    return Instant.now(clock);
  }
}
