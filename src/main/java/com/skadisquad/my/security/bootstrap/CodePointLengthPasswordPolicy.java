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
package com.skadisquad.my.security.bootstrap;

import com.skadisquad.my.security.PasswordLength;
import eu.jsentinel.jcustos.bootstrap.PasswordPolicy;

import java.util.OptionalInt;

/**
 * Minimum password length counted in Unicode code points. Replaces jCustos'
 * {@code MinimumLengthPasswordPolicy}, which compares the length of the {@code char[]} and so
 * counts UTF-16 units: a password of eight emoji would pass a minimum of fifteen.
 *
 * @param minimum the least number of code points, at least 1
 */
public record CodePointLengthPasswordPolicy(int minimum) implements PasswordPolicy {

  public CodePointLengthPasswordPolicy {
    if (minimum < 1) {
      throw new IllegalArgumentException("minimum must be >= 1");
    }
  }

  @Override
  public PasswordPolicyResult validate(char[] password) {
    return PasswordLength.meetsMinimum(password, minimum)
        ? PasswordPolicyResult.ok()
        : PasswordPolicyResult.violation(
            "Password must be at least " + minimum + " characters long.");
  }

  @Override
  public OptionalInt minLength() {
    return OptionalInt.of(minimum);
  }
}
