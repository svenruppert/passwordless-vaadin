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
package com.skadisquad.my.security;

/**
 * The length of a password as people count it: in Unicode code points, not in UTF-16 units.
 * {@link String#length()} counts a character outside the Basic Multilingual Plane (an emoji,
 * many CJK ideographs) twice, so eight emoji would pass as sixteen characters. Every minimum
 * length check of the application goes through here.
 */
public final class PasswordLength {

  private PasswordLength() {
  }

  /** Code points in {@code password}; {@code null} counts as empty. */
  public static int codePoints(CharSequence password) {
    return password == null ? 0 : Character.codePointCount(password, 0, password.length());
  }

  /** Code points in {@code password}; {@code null} counts as empty. */
  public static int codePoints(char[] password) {
    return password == null ? 0 : Character.codePointCount(password, 0, password.length);
  }

  /** Whether {@code password} has at least {@code minimum} code points. */
  public static boolean meetsMinimum(CharSequence password, int minimum) {
    return codePoints(password) >= minimum;
  }

  /** Whether {@code password} has at least {@code minimum} code points. */
  public static boolean meetsMinimum(char[] password, int minimum) {
    return codePoints(password) >= minimum;
  }
}
