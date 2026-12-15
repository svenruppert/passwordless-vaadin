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

package com.skadisquad.my.views.application;

import com.skadisquad.my.domain.Application;
import com.skadisquad.my.domain.ApplicationStatus;
import com.skadisquad.my.i18n.I18n;
import com.vaadin.flow.component.html.Div;

/**
 * The four status steps of the mockup: I Entwurf · II Abgeschickt ·
 * III In Prüfung · IV Entscheidung. The current step is underlined in gold.
 */
public class StatusSteps extends Div {

  public static final String CSS_CURRENT = "sq-steps-bar__step--current";
  public static final String CSS_DONE = "sq-steps-bar__step--done";

  public StatusSteps() {
    addClassName("sq-steps-bar");
  }

  public void show(Application application) {
    removeAll();
    ApplicationStatus status = application.status();
    add(step(1, status, I18n.tr("steps.draft", "I · Draft"),
        status == ApplicationStatus.DRAFT
            ? I18n.tr("steps.draft.active", "in progress")
            : I18n.tr("steps.done", "done")));
    add(step(2, status, I18n.tr("steps.submitted", "II · Submitted"),
        application.submittedAt() == null
            ? I18n.tr("steps.submitted.pending", "not yet")
            : I18n.tr("steps.submitted.on", "on {0}",
                ApplicationTexts.date(application.submittedAt()))));
    add(step(3, status, I18n.tr("steps.review", "III · In review"),
        switch (status) {
          case IN_REVIEW -> I18n.tr("steps.review.active", "the team is reading");
          case ACCEPTED, REJECTED -> I18n.tr("steps.done", "done");
          default -> I18n.tr("steps.review.pending", "by the team");
        }));
    add(step(4, status, I18n.tr("steps.decision", "IV · Decision"),
        switch (status) {
          case ACCEPTED -> ApplicationTexts.status(ApplicationStatus.ACCEPTED);
          case REJECTED -> ApplicationTexts.status(ApplicationStatus.REJECTED);
          default -> I18n.tr("steps.decision.pending", "accepted or declined");
        }));
  }

  private static Div step(int number, ApplicationStatus status, String title, String detail) {
    Div titleDiv = new Div(title);
    titleDiv.addClassName("sq-steps-bar__title");
    Div detailDiv = new Div(detail);
    detailDiv.addClassName("sq-steps-bar__detail");
    Div step = new Div(titleDiv, detailDiv);
    step.addClassName("sq-steps-bar__step");
    if (number == status.step()) {
      step.addClassName(CSS_CURRENT);
    } else if (number < status.step()) {
      step.addClassName(CSS_DONE);
    }
    return step;
  }
}
