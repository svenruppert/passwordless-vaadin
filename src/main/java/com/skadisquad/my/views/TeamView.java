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

package com.skadisquad.my.views;

import com.skadisquad.my.i18n.I18nSupport;
import com.skadisquad.my.security.roles.VisibleFor;
import com.skadisquad.my.views.ui.EmptyState;
import com.skadisquad.my.views.ui.PageHeader;
import com.vaadin.flow.component.Composite;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;

import static com.skadisquad.my.security.roles.AuthorizationRole.TEAM;

/**
 * Working area of the SkadiSquad team. Placeholder for now — the
 * application overview arrives in a later step. Restricted by
 * {@code @VisibleFor(TEAM)}.
 */
@Route(value = TeamView.NAV, layout = MainLayout.class)
@VisibleFor(TEAM)
public class TeamView extends Composite<VerticalLayout>
    implements I18nSupport {

  public static final String NAV = "team";

  // i18n keys
  private static final String K_TITLE = "team.title";
  private static final String K_SUBTITLE = "team.subtitle";
  private static final String K_EMPTY_TITLE = "team.empty.title";
  private static final String K_EMPTY_BODY = "team.empty.body";

  public TeamView() {
    VerticalLayout root = getContent();
    root.setSpacing(false);
    root.setPadding(false);
    root.getStyle().set("gap", "var(--lumo-space-l)");
    root.setAlignItems(FlexComponent.Alignment.STRETCH);

    root.add(new PageHeader(
        tr(K_TITLE, "Team"),
        tr(K_SUBTITLE, "Applications for the SkadiSquad winter training")));
    root.add(new EmptyState(VaadinIcon.USERS,
        tr(K_EMPTY_TITLE, "No applications yet"),
        tr(K_EMPTY_BODY,
            "Incoming applications will be listed here for review.")));
  }
}
