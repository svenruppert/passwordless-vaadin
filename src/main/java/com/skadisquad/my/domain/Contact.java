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

import java.io.Serializable;
import java.util.regex.Pattern;

/** Section "Kontakt": who applies and how to reach them. */
public record Contact(String name, String email, String residence) implements Serializable {

  private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

  public static final Contact EMPTY = new Contact("", "", "");

  public Contact {
    name = Texts.orEmpty(name);
    email = Texts.orEmpty(email);
    residence = Texts.orEmpty(residence);
  }

  /** A deliberately loose plausibility check; the mailbox itself is never verified here. */
  public static boolean isPlausibleEmail(String candidate) {
    return candidate != null && EMAIL.matcher(candidate.strip()).matches();
  }
}
