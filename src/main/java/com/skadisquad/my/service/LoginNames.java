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

import java.util.Locale;

/**
 * Applicants sign in with their e-mail address, which serves as the login
 * name. E-mail addresses are compared case-insensitively; the classic
 * user names of the bootstrap administrator (no {@code @}) stay as typed.
 */
public final class LoginNames {

  private LoginNames() {
  }

  public static String normalize(String loginName) {
    if (loginName == null) {
      return null;
    }
    if (loginName.indexOf('@') < 0) {
      return loginName;
    }
    return loginName.strip().toLowerCase(Locale.ROOT);
  }
}
