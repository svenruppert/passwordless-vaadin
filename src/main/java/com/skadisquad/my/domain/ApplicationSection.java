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

/** The sections of the application form, in the order the form shows them. */
public enum ApplicationSection {
  CONTACT(false),
  SCOPE(false),
  EXPERIENCE(false),
  BODY(false),
  HEALTH(true),
  MOTIVATION(false),
  QUESTIONS(true),
  CONSENT(false);

  private final boolean optional;

  ApplicationSection(boolean optional) {
    this.optional = optional;
  }

  /** Optional sections never block submitting. */
  public boolean optional() {
    return optional;
  }
}
