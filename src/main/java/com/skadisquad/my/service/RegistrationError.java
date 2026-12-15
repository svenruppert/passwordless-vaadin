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

/** Why a registration was refused. */
public enum RegistrationError {
  NAME_REQUIRED,
  EMAIL_INVALID,
  PASSWORD_TOO_SHORT,
  PASSWORD_MISMATCH,
  PASSWORD_COMPROMISED,
  CONSENT_REQUIRED,
  /** An account with this e-mail address exists already. */
  EMAIL_TAKEN,
  /** Too many registrations from this client address in a short time. */
  RATE_LIMITED
}
