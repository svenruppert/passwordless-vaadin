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

import com.skadisquad.my.i18n.AppI18NProvider;
import com.skadisquad.my.i18n.AppLocales;
import com.svenruppert.dependencies.core.logger.HasLogger;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.i18n.I18NProvider;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.router.Location;
import com.vaadin.flow.server.VaadinServiceInitListener;
import com.vaadin.flow.server.VaadinSession;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Applies the UI language on every freshly created {@link UI}:
 *
 * <ol>
 *   <li>{@code ?lang=<code>} on the navigated location (set by
 *       {@link LocaleSwitcher}), remembered in the Vaadin session — applied in
 *       a UI-level before-enter listener, i.e. before the view is created;</li>
 *   <li>otherwise the language remembered in the session;</li>
 *   <li>otherwise the default language ({@link AppLocales#defaultLocale()},
 *       German) — independent of the browser's {@code Accept-Language}.</li>
 * </ol>
 *
 * <p>Registered via
 * {@code META-INF/services/com.vaadin.flow.server.VaadinServiceInitListener}.
 */
public class SessionPreferencesInitListener implements VaadinServiceInitListener, HasLogger {

  public static final String ATTR_LOCALE = "app.preferredLocale";
  public static final String PARAM_LANG = "lang";

  @Override
  public void serviceInit(ServiceInitEvent event) {
    I18NProvider chosen = event.getSource().getInstantiator().getI18NProvider();
    if (!(chosen instanceof AppI18NProvider)) {
      logger().warn("Vaadin is not using AppI18NProvider but {} — check the i18n.provider init parameter",
          chosen == null ? "<none>" : chosen.getClass().getName());
    }
    event.getSource().addUIInitListener(uiInit -> {
      UI ui = uiInit.getUI();
      VaadinSession session = ui.getSession();
      if (session != null) {
        applyLocale(ui, session);
        ui.addBeforeEnterListener(enter -> langParameter(enter.getLocation())
            .ifPresent(locale -> {
              session.setAttribute(ATTR_LOCALE, locale);
              session.setLocale(locale);
              ui.setLocale(locale);
            }));
      }
    });
  }

  private static void applyLocale(UI ui, VaadinSession session) {
    Locale locale = session.getAttribute(ATTR_LOCALE) instanceof Locale stored
        ? stored
        : AppLocales.defaultLocale();
    session.setLocale(locale);
    ui.setLocale(locale);
  }

  /** The supported locale named by {@code ?lang=}, if any. */
  public static Optional<Locale> langParameter(Location location) {
    List<String> values = location.getQueryParameters().getParameters()
        .getOrDefault(PARAM_LANG, List.of());
    return values.stream()
        .filter(value -> value != null && !value.isBlank())
        .map(value -> Locale.forLanguageTag(value.strip()))
        .filter(AppLocales::supported)
        .map(locale -> Locale.of(locale.getLanguage()))
        .findFirst();
  }
}
