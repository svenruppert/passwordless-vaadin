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

import com.skadisquad.my.i18n.I18n;
import com.vaadin.flow.component.HasComponents;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;

/**
 * Thin notice for the trial operation: real applications still go through
 * the form on the website. Shown on the start page, the registration and
 * the applicant area; production switches it off with
 * {@code -Dapp.trial.banner=false} or {@code APP_TRIAL_BANNER=false}.
 */
public final class TrialBanner extends Div {

  public static final String ID = "trial-banner";
  public static final String ENABLED_PROPERTY = "app.trial.banner";
  public static final String ENABLED_ENV = "APP_TRIAL_BANNER";
  /** The application form on the website (Hugo {@code applyURL}). */
  public static final String APPLY_URL = "https://skadisquad.com/anfrage/";

  private static final String K_TEXT = "trial.banner.text";
  private static final String K_LINK = "trial.banner.link";

  public TrialBanner() {
    setId(ID);
    addClassName("sq-trial");
    Span text = new Span(I18n.tr(K_TEXT, "Trial operation – please do not send real applications."));
    Anchor link = Sq.external(
        I18n.tr(K_LINK, "Applications are still handled through skadisquad.com."), APPLY_URL);
    add(text, new Span(" "), link);
  }

  /** Puts the banner first into {@code target}, unless it is switched off. */
  public static void addTo(HasComponents target) {
    if (enabled()) {
      target.addComponentAsFirst(new TrialBanner());
    }
  }

  /** {@code true} unless the property or the environment variable says {@code false}. */
  public static boolean enabled() {
    String configured = System.getProperty(ENABLED_PROPERTY);
    if (configured == null || configured.isBlank()) {
      configured = System.getenv(ENABLED_ENV);
    }
    return enabledBy(configured);
  }

  /** The switch logic: only an explicit {@code false} (any case) turns the banner off. */
  public static boolean enabledBy(String configured) {
    return configured == null || !"false".equalsIgnoreCase(configured.strip());
  }
}
