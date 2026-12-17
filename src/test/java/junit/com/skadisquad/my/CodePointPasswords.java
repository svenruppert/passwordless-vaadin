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
package junit.com.skadisquad.my;

/**
 * Passwords whose length differs in code points and UTF-16 units: each U+1F600 (grinning face)
 * is one code point but two {@code char}s. The minimum is 15 code points.
 */
public final class CodePointPasswords {

  /** One code point, two UTF-16 units. */
  public static final String EMOJI = new String(Character.toChars(0x1F600));
  /** 8 code points, 16 UTF-16 units: long enough only when counted in units. */
  public static final String EIGHT_EMOJI = EMOJI.repeat(8);
  /** 14 code points (9 letters, 5 emoji), 19 UTF-16 units: one code point too few. */
  public static final String FOURTEEN_MIXED = "Nordlicht" + EMOJI.repeat(5);
  /** Exactly 15 code points (9 letters, 6 emoji), 21 UTF-16 units: just enough. */
  public static final String FIFTEEN_MIXED = "Nordlicht" + EMOJI.repeat(6);

  private CodePointPasswords() {
  }
}
