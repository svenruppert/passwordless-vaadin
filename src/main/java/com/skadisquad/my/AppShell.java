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

package com.skadisquad.my;

import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.component.page.ColorScheme;
import com.vaadin.flow.component.page.Meta;
import com.vaadin.flow.component.page.Push;
import com.vaadin.flow.component.page.Viewport;
import com.vaadin.flow.server.AppShellSettings;
import com.vaadin.flow.server.PWA;
import com.vaadin.flow.theme.Theme;

/**
 * App shell: viewport, page metadata, server push and the theme. The
 * {@code my-theme} folder carries the SkadiSquad design on top of Lumo's
 * dark variant (the design is dark only).
 */
@Meta(name = "author", content = "Sven Ruppert")
@Meta(name = "theme-color", content = "#0B0F16")
@Viewport("width=device-width, initial-scale=1.0")
@PWA(name = "my.skadisquad.com", shortName = "SkadiSquad")
@Theme("my-theme")
@ColorScheme(ColorScheme.Value.DARK)
@Push
public class AppShell
    implements AppShellConfigurator {

  @Override
  public void configurePage(AppShellSettings settings) {
    settings.setPageTitle("SkadiSquad");
  }
}
