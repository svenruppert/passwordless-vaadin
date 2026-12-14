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
import com.skadisquad.my.security.model.AppUser;
import com.skadisquad.my.security.roles.VisibleFor;
import com.skadisquad.my.views.ui.EmptyState;
import com.skadisquad.my.views.ui.PageHeader;
import eu.jsentinel.jcustos.authorization.api.SubjectStores;
import com.vaadin.flow.component.Composite;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;

import static com.skadisquad.my.security.roles.AuthorizationRole.APPLICANT;

/**
 * Personal area of an applicant. Placeholder for now — the application
 * form arrives in a later step. Restricted by
 * {@code @VisibleFor(APPLICANT)}.
 */
@Route(value = MyApplicationView.NAV, layout = MainLayout.class)
@VisibleFor(APPLICANT)
public class MyApplicationView extends Composite<VerticalLayout>
    implements I18nSupport {

  public static final String NAV = "my-application";

  // i18n keys
  private static final String K_TITLE = "myApplication.title";
  private static final String K_SUBTITLE = "myApplication.subtitle";
  private static final String K_EMPTY_TITLE = "myApplication.empty.title";
  private static final String K_EMPTY_BODY = "myApplication.empty.body";

  public MyApplicationView() {
    String displayName = SubjectStores.subjectStore()
        .currentSubject(AppUser.class)
        .map(AppUser::name)
        .orElse("");

    VerticalLayout root = getContent();
    root.setSpacing(false);
    root.setPadding(false);
    root.getStyle().set("gap", "var(--lumo-space-l)");
    root.setAlignItems(FlexComponent.Alignment.STRETCH);

    root.add(new PageHeader(
        tr(K_TITLE, "My application"),
        tr(K_SUBTITLE, "Signed in as {0}", displayName)));
    root.add(new EmptyState(VaadinIcon.FILE_TEXT_O,
        tr(K_EMPTY_TITLE, "No application yet"),
        tr(K_EMPTY_BODY,
            "The application form for the SkadiSquad winter training "
                + "will appear here.")));
  }
}
