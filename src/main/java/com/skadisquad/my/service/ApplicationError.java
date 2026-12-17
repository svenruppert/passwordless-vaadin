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

/** Why an application operation was refused. */
public enum ApplicationError {
  /** There is no application for this account (or the team may not see it). */
  NOT_FOUND,
  /** The application is no draft any more and cannot be edited. */
  NOT_EDITABLE,
  /** Required answers or the consent are missing. */
  INCOMPLETE,
  /** The status does not allow this step. */
  INVALID_TRANSITION,
  /** The signed-in subject may not perform this operation. */
  FORBIDDEN
}
