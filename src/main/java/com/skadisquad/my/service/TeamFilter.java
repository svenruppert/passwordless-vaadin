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

import com.skadisquad.my.domain.ApplicationStatus;

/** The status filter of the team list. Drafts never appear. */
public enum TeamFilter {
  ALL(null),
  SUBMITTED(ApplicationStatus.SUBMITTED),
  IN_REVIEW(ApplicationStatus.IN_REVIEW),
  ACCEPTED(ApplicationStatus.ACCEPTED),
  REJECTED(ApplicationStatus.REJECTED);

  private final ApplicationStatus status;

  TeamFilter(ApplicationStatus status) {
    this.status = status;
  }

  public boolean matches(ApplicationStatus candidate) {
    return candidate.visibleToTeam() && (status == null || status == candidate);
  }
}
