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
import com.svenruppert.dependencies.core.logger.HasLogger;
import com.svenruppert.functional.result.Result;

import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Use cases around applications — the applicant's draft, submit and
 * withdraw, and the team's review and decision. Views stay thin and call
 * this service; it enforces the status rules and the health-data invariant
 * ({@link ApplicationContent#normalized()}).
 */
public final class ApplicationService implements HasLogger {

  private static final Comparator<Application> NEWEST_SUBMISSION_FIRST =
      Comparator.comparing(Application::submittedAt,
          Comparator.nullsLast(Comparator.reverseOrder()));

  private final ApplicationRepository repository;
  private final Clock clock;

  public ApplicationService(ApplicationRepository repository, Clock clock) {
    this.repository = Objects.requireNonNull(repository, "repository");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  // ── Applicant ──────────────────────────────────────────────────

  /** The applicant's own application, whatever its status. */
  public Optional<Application> findOwn(long ownerId) {
    return repository.findByOwner(ownerId);
  }

  /**
   * The applicant's application; a fresh draft (contact prefilled) is
   * created when there is none yet.
   */
  public synchronized Application openOrCreate(long ownerId, String name, String email) {
    return repository.findByOwner(ownerId).orElseGet(() -> {
      Application draft = Application.draft(ownerId,
          ApplicationContent.startingWith(name, email), now());
      repository.save(draft);
      logger().info("Created draft application for account {}", ownerId);
      return draft;
    });
  }

  /** Stores the content of a draft. */
  public synchronized Result<Application, ApplicationError> saveDraft(
      long ownerId, ApplicationContent content) {
    Optional<Application> current = repository.findByOwner(ownerId);
    if (current.isEmpty()) {
      return Result.failure(ApplicationError.NOT_FOUND);
    }
    if (!current.get().status().editableByApplicant()) {
      return Result.failure(ApplicationError.NOT_EDITABLE);
    }
    Application saved = current.get().withContent(content, now());
    repository.save(saved);
    return Result.success(saved);
  }

  /** Stores the content and submits it, provided it is complete. */
  public synchronized Result<Application, ApplicationError> submit(
      long ownerId, ApplicationContent content) {
    Result<Application, ApplicationError> saved =
        saveDraft(ownerId, Objects.requireNonNull(content, "content"));
    if (saved.isFailure()) {
      return saved;
    }
    Application draft = saved.getOrThrow();
    if (!draft.content().isSubmittable()) {
      return Result.failure(ApplicationError.INCOMPLETE);
    }
    Application submitted = draft.withStatus(ApplicationStatus.SUBMITTED, now());
    repository.save(submitted);
    logger().info("Application of account {} submitted", ownerId);
    return Result.success(submitted);
  }

  /** Takes a submitted application back; it becomes an editable draft again. */
  public synchronized Result<Application, ApplicationError> withdraw(long ownerId) {
    return transition(ownerId, ApplicationStatus::withdrawable, ApplicationStatus.DRAFT);
  }

  /** Removes the applicant's application for good. */
  public synchronized boolean deleteOwn(long ownerId) {
    boolean deleted = repository.deleteByOwner(ownerId);
    if (deleted) {
      logger().info("Application of account {} deleted", ownerId);
    }
    return deleted;
  }

  // ── Team ───────────────────────────────────────────────────────

  /** Applications the team may see (never drafts), newest submission first. */
  public List<Application> forTeam(TeamFilter filter) {
    TeamFilter effective = filter == null ? TeamFilter.ALL : filter;
    return repository.findAll().stream()
        .filter(application -> effective.matches(application.status()))
        .sorted(NEWEST_SUBMISSION_FIRST)
        .toList();
  }

  /** One application as the team sees it; drafts are reported as not found. */
  public Optional<Application> findForTeam(long ownerId) {
    return repository.findByOwner(ownerId)
        .filter(application -> application.status().visibleToTeam());
  }

  /** Marks a submitted (or already decided) application as under review. */
  public synchronized Result<Application, ApplicationError> startReview(long ownerId) {
    return transition(ownerId,
        status -> status == ApplicationStatus.SUBMITTED || status.decided(),
        ApplicationStatus.IN_REVIEW);
  }

  /** Accepts or rejects; the note is shown to the applicant. */
  public synchronized Result<Application, ApplicationError> decide(
      long ownerId, ApplicationStatus decision, String note) {
    if (decision == null || !decision.decided()) {
      return Result.failure(ApplicationError.INVALID_TRANSITION);
    }
    Optional<Application> current = findForTeam(ownerId);
    if (current.isEmpty()) {
      return Result.failure(ApplicationError.NOT_FOUND);
    }
    Application decided = current.get().withDecision(decision,
        note == null ? "" : note.strip(), now());
    repository.save(decided);
    logger().info("Application of account {} decided: {}", ownerId, decision);
    return Result.success(decided);
  }

  // ── Internal ───────────────────────────────────────────────────

  private Result<Application, ApplicationError> transition(
      long ownerId, java.util.function.Predicate<ApplicationStatus> allowedFrom,
      ApplicationStatus target) {
    Optional<Application> current = repository.findByOwner(ownerId);
    if (current.isEmpty()) {
      return Result.failure(ApplicationError.NOT_FOUND);
    }
    if (!allowedFrom.test(current.get().status())) {
      return Result.failure(ApplicationError.INVALID_TRANSITION);
    }
    Application next = current.get().withStatus(target, now());
    repository.save(next);
    logger().info("Application of account {}: {} -> {}", ownerId,
        current.get().status(), target);
    return Result.success(next);
  }

  private Instant now() {
    return Instant.now(clock);
  }
}
