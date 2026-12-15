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

package com.skadisquad.my.domain;

import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

/**
 * One applicant's application. There is at most one per account; the
 * account id ({@link #ownerId()}) is the key.
 *
 * <p>Immutable: every change produces a new instance that the
 * {@code ApplicationService} stores.
 */
public record Application(long ownerId,
                          ApplicationContent content,
                          ApplicationStatus status,
                          Instant createdAt,
                          Instant updatedAt,
                          Instant submittedAt,
                          Instant decidedAt,
                          String decisionNote) implements Serializable {

  public Application {
    content = Objects.requireNonNullElse(content, ApplicationContent.EMPTY);
    status = Objects.requireNonNullElse(status, ApplicationStatus.DRAFT);
    Objects.requireNonNull(createdAt, "createdAt");
    updatedAt = Objects.requireNonNullElse(updatedAt, createdAt);
    decisionNote = Texts.orEmpty(decisionNote);
  }

  /** A new draft. */
  public static Application draft(long ownerId, ApplicationContent content, Instant now) {
    return new Application(ownerId, content.normalized(), ApplicationStatus.DRAFT,
        now, now, null, null, "");
  }

  public Application withContent(ApplicationContent newContent, Instant now) {
    return new Application(ownerId, newContent.normalized(), status, createdAt, now,
        submittedAt, decidedAt, decisionNote);
  }

  public Application withStatus(ApplicationStatus newStatus, Instant now) {
    Instant submitted = newStatus == ApplicationStatus.SUBMITTED ? now : submittedAt;
    Instant decided = newStatus.decided() ? now : null;
    String note = newStatus.decided() ? decisionNote : "";
    if (newStatus == ApplicationStatus.DRAFT) {
      submitted = null;
    }
    return new Application(ownerId, content, newStatus, createdAt, now,
        submitted, decided, note);
  }

  public Application withDecision(ApplicationStatus decision, String note, Instant now) {
    if (!decision.decided()) {
      throw new IllegalArgumentException("not a decision: " + decision);
    }
    return new Application(ownerId, content, decision, createdAt, now,
        submittedAt, now, note);
  }
}
