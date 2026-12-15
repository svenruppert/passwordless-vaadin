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

package com.skadisquad.my.i18n;

import java.util.List;
import java.util.Locale;

/**
 * The languages of the UI. German is the default — the website is German —
 * and English is the second language (switchable, e.g. for screenshots).
 *
 * <p>The default can be overridden with the system property
 * {@value #DEFAULT_PROPERTY} (or the environment variable
 * {@value #DEFAULT_ENV}), e.g. {@code -Dapp.default.locale=en}; the test
 * suite uses that to assert on the English fallback texts.
 */
public final class AppLocales {

  public static final String DEFAULT_PROPERTY = "app.default.locale";
  public static final String DEFAULT_ENV = "APP_DEFAULT_LOCALE";

  /** Supported locales, default first. */
  public static final List<Locale> SUPPORTED = List.of(Locale.GERMAN, Locale.ENGLISH);

  private AppLocales() {
  }

  /** The configured default locale (German unless overridden). */
  public static Locale defaultLocale() {
    String configured = System.getProperty(DEFAULT_PROPERTY);
    if (configured == null || configured.isBlank()) {
      configured = System.getenv(DEFAULT_ENV);
    }
    if (configured == null || configured.isBlank()) {
      return Locale.GERMAN;
    }
    return supported(Locale.forLanguageTag(configured.strip())) ? Locale.forLanguageTag(configured.strip())
        : Locale.GERMAN;
  }

  /** {@code true} for a locale whose language is one of {@link #SUPPORTED}. */
  public static boolean supported(Locale locale) {
    return locale != null && SUPPORTED.stream()
        .anyMatch(candidate -> candidate.getLanguage().equals(locale.getLanguage()));
  }
}
