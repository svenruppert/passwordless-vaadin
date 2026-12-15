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

/** How far a section of the form is filled in. */
public enum SectionState {
  /** All required answers are given (or, for optional sections, something is given). */
  COMPLETE,
  /** Some, but not all required answers are given. */
  STARTED,
  /** Nothing given yet in a required section. */
  OPEN,
  /** Nothing given in a voluntary section — which is fine. */
  VOLUNTARY
}
