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
package junit.com.skadisquad.my.security.bootstrap;

import com.skadisquad.my.security.bootstrap.BootstrapWiring;
import com.skadisquad.my.security.bootstrap.CodePointLengthPasswordPolicy;
import eu.jsentinel.jcustos.bootstrap.PasswordPolicy;
import junit.com.skadisquad.my.TestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.OptionalInt;

import static junit.com.skadisquad.my.CodePointPasswords.EIGHT_EMOJI;
import static junit.com.skadisquad.my.CodePointPasswords.FIFTEEN_MIXED;
import static junit.com.skadisquad.my.CodePointPasswords.FOURTEEN_MIXED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("CodePointLengthPasswordPolicy — minimum length in code points")
class CodePointLengthPasswordPolicyTest {

  private final PasswordPolicy policy = new CodePointLengthPasswordPolicy(15);

  @Test
  @DisplayName("8 emoji (16 UTF-16 units) and a 14-code-point mix are rejected, 15 accepted")
  void countsCodePoints() {
    assertFalse(policy.validate(EIGHT_EMOJI.toCharArray()).valid());
    assertFalse(policy.validate(FOURTEEN_MIXED.toCharArray()).valid());
    assertTrue(policy.validate(FIFTEEN_MIXED.toCharArray()).valid());
    assertFalse(policy.validate(null).valid());
    assertEquals("Password must be at least 15 characters long.",
        policy.validate(FOURTEEN_MIXED.toCharArray()).reason());
  }

  @Test
  @DisplayName("minLength() reports the minimum, a minimum below 1 is refused")
  void minLength() {
    assertEquals(OptionalInt.of(15), policy.minLength());
    assertThrows(IllegalArgumentException.class, () -> new CodePointLengthPasswordPolicy(0));
  }

  @Test
  @DisplayName("the bootstrap wiring uses it with the application minimum")
  void wiredIntoBootstrap() {
    TestSupport.seedAdminAndResetBootstrap();
    PasswordPolicy wired = BootstrapWiring.instance().policy();
    assertInstanceOf(CodePointLengthPasswordPolicy.class, wired);
    assertEquals(OptionalInt.of(BootstrapWiring.MIN_PASSWORD_LENGTH), wired.minLength());
    assertFalse(wired.validate(EIGHT_EMOJI.toCharArray()).valid());
    assertTrue(wired.validate(FIFTEEN_MIXED.toCharArray()).valid());
  }
}
