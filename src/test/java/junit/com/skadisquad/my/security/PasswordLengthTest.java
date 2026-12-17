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
package junit.com.skadisquad.my.security;

import com.skadisquad.my.security.PasswordLength;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static junit.com.skadisquad.my.CodePointPasswords.EIGHT_EMOJI;
import static junit.com.skadisquad.my.CodePointPasswords.FIFTEEN_MIXED;
import static junit.com.skadisquad.my.CodePointPasswords.FOURTEEN_MIXED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("PasswordLength — counts code points, not UTF-16 units")
class PasswordLengthTest {

  @Test
  @DisplayName("characters outside the BMP count once")
  void countsCodePoints() {
    assertEquals(16, EIGHT_EMOJI.length(), "precondition: two units per emoji");
    assertEquals(8, PasswordLength.codePoints(EIGHT_EMOJI));
    assertEquals(14, PasswordLength.codePoints(FOURTEEN_MIXED));
    assertEquals(15, PasswordLength.codePoints(FIFTEEN_MIXED));
    assertEquals(15, PasswordLength.codePoints(FIFTEEN_MIXED.toCharArray()));
    assertEquals(0, PasswordLength.codePoints((String) null));
    assertEquals(0, PasswordLength.codePoints((char[]) null));
  }

  @Test
  @DisplayName("the minimum of 15 holds for code points")
  void meetsMinimum() {
    assertFalse(PasswordLength.meetsMinimum(EIGHT_EMOJI, 15));
    assertFalse(PasswordLength.meetsMinimum(FOURTEEN_MIXED, 15));
    assertFalse(PasswordLength.meetsMinimum(FOURTEEN_MIXED.toCharArray(), 15));
    assertTrue(PasswordLength.meetsMinimum(FIFTEEN_MIXED, 15));
    assertTrue(PasswordLength.meetsMinimum(FIFTEEN_MIXED.toCharArray(), 15));
  }
}
