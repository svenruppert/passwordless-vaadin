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

/**
 * Life cycle of an application: I Entwurf, II Abgeschickt, III In Prüfung,
 * IV Entscheidung (Zusage or Absage).
 *
 * <p>Withdrawing a submitted application returns it to {@link #DRAFT}; the
 * team does not see drafts.
 */
public enum ApplicationStatus {
  DRAFT,
  SUBMITTED,
  IN_REVIEW,
  ACCEPTED,
  REJECTED;

  /** Drafts are private to the applicant. */
  public boolean visibleToTeam() {
    return this != DRAFT;
  }

  /** Only drafts can be edited. */
  public boolean editableByApplicant() {
    return this == DRAFT;
  }

  /** The applicant may withdraw until the team has decided. */
  public boolean withdrawable() {
    return this == SUBMITTED || this == IN_REVIEW;
  }

  public boolean decided() {
    return this == ACCEPTED || this == REJECTED;
  }

  /** Position on the four-step status bar (1–4). */
  public int step() {
    return switch (this) {
      case DRAFT -> 1;
      case SUBMITTED -> 2;
      case IN_REVIEW -> 3;
      case ACCEPTED, REJECTED -> 4;
    };
  }
}
