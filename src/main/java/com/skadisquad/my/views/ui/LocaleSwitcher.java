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

package com.skadisquad.my.views.ui;

import com.skadisquad.my.i18n.AppLocales;
import com.svenruppert.dependencies.core.logger.HasLogger;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.server.VaadinSession;

import java.util.Locale;

/**
 * Language switch "DE · EN" in the header. A click stores the choice in the
 * Vaadin session and reloads the page with {@code ?lang=<code>}, so
 * {@link SessionPreferencesInitListener} applies the locale before any
 * view renders.
 */
public class LocaleSwitcher extends Div implements HasLogger {

  public LocaleSwitcher() {
    addClassName("sq-lang");
    Locale current = currentLocale();
    boolean first = true;
    for (Locale locale : AppLocales.SUPPORTED) {
      if (!first) {
        Span separator = new Span("·");
        separator.addClassName("sq-lang__sep");
        add(separator);
      }
      first = false;
      Button button = new Button(locale.getLanguage().toUpperCase(Locale.ROOT));
      button.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
      button.addClassName("sq-lang__option");
      if (current.getLanguage().equals(locale.getLanguage())) {
        button.addClassName("sq-lang__option--active");
        button.getElement().setAttribute("aria-current", "true");
      }
      button.getElement().setAttribute("lang", locale.getLanguage());
      button.getElement().setAttribute("title", locale.getDisplayLanguage(locale));
      button.addClickListener(e -> switchTo(locale));
      add(button);
    }
  }

  private static Locale currentLocale() {
    UI ui = UI.getCurrent();
    if (ui != null && ui.getLocale() != null) {
      return ui.getLocale();
    }
    return AppLocales.defaultLocale();
  }

  private void switchTo(Locale locale) {
    UI ui = UI.getCurrent();
    if (ui == null) {
      return;
    }
    logger().info("LocaleSwitcher: switching to {}", locale.toLanguageTag());
    VaadinSession session = ui.getSession();
    if (session != null) {
      session.setLocale(locale);
      session.setAttribute(SessionPreferencesInitListener.ATTR_LOCALE, locale);
    }
    ui.setLocale(locale);
    String path = ui.getInternals().getActiveViewLocation().getPath();
    ui.getPage().setLocation("./" + path + "?" + SessionPreferencesInitListener.PARAM_LANG
        + "=" + locale.getLanguage());
  }
}
