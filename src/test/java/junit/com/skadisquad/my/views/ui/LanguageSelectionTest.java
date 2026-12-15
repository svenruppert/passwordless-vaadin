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

package junit.com.skadisquad.my.views.ui;

import com.skadisquad.my.i18n.AppLocales;
import com.skadisquad.my.views.ui.SessionPreferencesInitListener;
import com.vaadin.flow.router.Location;
import com.vaadin.flow.router.QueryParameters;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("Language selection — ?lang parameter and default locale")
class LanguageSelectionTest {

  @Test
  @DisplayName("?lang=en and ?lang=de select a supported language, others are ignored")
  void langParameter() {
    assertEquals(Optional.of(Locale.ENGLISH), lang("en"));
    assertEquals(Optional.of(Locale.GERMAN), lang("de-AT"));
    assertEquals(Optional.empty(), lang("fr"));
    assertEquals(Optional.empty(),
        SessionPreferencesInitListener.langParameter(new Location("team")));
  }

  @Test
  @DisplayName("German is the default and listed first; the test JVM overrides it to English")
  void defaults() {
    assertEquals(Locale.GERMAN, AppLocales.SUPPORTED.getFirst());
    assertEquals(Locale.ENGLISH, AppLocales.defaultLocale(),
        "surefire sets app.default.locale=en");
  }

  private static Optional<Locale> lang(String value) {
    return SessionPreferencesInitListener.langParameter(
        new Location("my-application", QueryParameters.simple(Map.of("lang", value))));
  }
}
