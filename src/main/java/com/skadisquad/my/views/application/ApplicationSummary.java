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

import com.skadisquad.my.domain.ApplicationContent;
import com.skadisquad.my.domain.ApplicationSection;
import com.skadisquad.my.domain.HealthAndProvisions;
import com.skadisquad.my.views.ui.Sq;
import com.vaadin.flow.component.html.DescriptionList;
import com.vaadin.flow.component.html.Div;

/**
 * Read-only rendering of a complete application, section by section — the
 * team's detail view. It includes the voluntary health data, which is why
 * only the team area uses it.
 */
public class ApplicationSummary extends Div {

  public ApplicationSummary(ApplicationContent content) {
    addClassName("sq-summary");
    section(ApplicationSection.CONTACT,
        FormField.NAME, content.contact().name(),
        FormField.EMAIL, content.contact().email(),
        FormField.RESIDENCE, content.contact().residence());
    section(ApplicationSection.SCOPE,
        FormField.TIMEFRAME, content.scope().timeframe(),
        FormField.FORMAT, ApplicationTexts.option(content.scope().format()),
        FormField.GROUP_SIZE, content.scope().groupSize() == null
            ? "" : String.valueOf(content.scope().groupSize()));
    section(ApplicationSection.EXPERIENCE,
        FormField.OUTDOOR, ApplicationTexts.option(content.experience().outdoor()),
        FormField.WINTER, ApplicationTexts.option(content.experience().winter()),
        FormField.COOKING, ApplicationTexts.option(content.experience().cooking()),
        FormField.COLD_NIGHTS, content.experience().coldNights());
    section(ApplicationSection.BODY,
        FormField.ENDURANCE, ApplicationTexts.option(content.body().endurance()),
        FormField.STRENGTH, ApplicationTexts.option(content.body().strength()),
        FormField.LIMITS, content.body().limits());
    HealthAndProvisions health = content.health();
    section(ApplicationSection.HEALTH,
        FormField.HEALTH_CONSENT, ApplicationTexts.yesNo(content.consent().healthDataConsent()),
        FormField.DIET, health.diet() == null ? "" : ApplicationTexts.option(health.diet()),
        FormField.ALLERGIES, health.allergies(),
        FormField.INTOLERANCES, health.intolerances(),
        FormField.MEDICAL, health.medicalNotes(),
        FormField.COLD_ISSUES, health.coldOrStrainIssues(),
        FormField.HOT_DRINKS, health.hotDrinks(),
        FormField.SHARE_PROVISIONS, ApplicationTexts.yesNo(health.sharesProvisions()));
    section(ApplicationSection.MOTIVATION,
        FormField.WHY, content.motivation().why(),
        FormField.TAKEAWAY, content.motivation().takeaway(),
        FormField.PLANS, content.motivation().plans());
    section(ApplicationSection.QUESTIONS,
        FormField.QUESTIONS, content.openQuestions());
    section(ApplicationSection.CONSENT,
        FormField.PRIVACY, ApplicationTexts.yesNo(content.consent().privacyNoticeAccepted()));
  }

  /** Pairs of (field, value); empty values are shown as a dash. */
  private void section(ApplicationSection section, Object... pairs) {
    DescriptionList list = new DescriptionList();
    for (int i = 0; i < pairs.length; i += 2) {
      FormField field = (FormField) pairs[i];
      String value = (String) pairs[i + 1];
      list.add(new DescriptionList.Term(field.label()),
          new DescriptionList.Description(value == null || value.isBlank() ? "–" : value));
    }
    Div block = new Div(Sq.label(ApplicationTexts.sectionTitle(section)), list);
    block.addClassName("sq-summary__section");
    add(block);
  }
}
