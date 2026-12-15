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
import com.skadisquad.my.views.PublicHomeView;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.RouterLink;

/**
 * Two-column frame of the login and registration pages (mockup "Login"):
 * the aurora photo with logo and quote on one side, the form on the other.
 * On narrow screens the photo becomes a band above the form.
 */
public class AuthShell extends Div {

  private static final String K_QUOTE = "auth.quote";
  private static final String K_LOGO_ALT = "layout.logo.alt";

  private final Div form = new Div();

  public AuthShell() {
    addClassName("sq-auth");

    RouterLink home = new RouterLink(PublicHomeView.class);
    home.addClassName("sq-auth__brand");
    Span name = new Span("SKADISQUAD");
    name.addClassName("sq-brand__name");
    home.add(Sq.logo(I18n.tr(K_LOGO_ALT, "SkadiSquad logo")), name);

    Paragraph quote = new Paragraph(I18n.tr(K_QUOTE,
        "Less shelter and more cold with every year. Signing in works the other way round."));
    quote.addClassName("sq-auth__quote");

    Div side = new Div(home, quote);
    side.addClassName("sq-auth__side");

    form.addClassName("sq-auth__form-inner");
    Div formPanel = new Div(form);
    formPanel.addClassName("sq-auth__form");

    add(side, formPanel);
  }

  /** Adds content to the form column. */
  public AuthShell withContent(Component... components) {
    form.add(components);
    return this;
  }
}
