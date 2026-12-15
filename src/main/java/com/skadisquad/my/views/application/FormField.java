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

import com.skadisquad.my.i18n.I18n;

/** Labels of the application form's fields, shared by the form and the team's read view. */
public enum FormField {
  NAME("form.contact.name", "Name"),
  EMAIL("form.contact.email", "E-mail"),
  RESIDENCE("form.contact.residence", "Place of residence"),
  TIMEFRAME("form.scope.timeframe", "Preferred time frame"),
  FORMAT("form.scope.format", "Individually or as a group"),
  GROUP_SIZE("form.scope.groupSize", "Group size"),
  OUTDOOR("form.experience.outdoor", "Outdoor experience"),
  WINTER("form.experience.winter", "Winter experience"),
  COOKING("form.experience.cooking", "Experience cooking outdoors"),
  COLD_NIGHTS("form.experience.coldNights", "Nights in the cold"),
  ENDURANCE("form.body.endurance", "Endurance"),
  STRENGTH("form.body.strength", "Strength / calisthenics"),
  LIMITS("form.body.limits", "Known limits, injuries, restrictions"),
  HEALTH_CONSENT("form.health.consent.short", "Consent to health data"),
  DIET("form.health.diet", "Diet"),
  ALLERGIES("form.health.allergies", "Allergies"),
  INTOLERANCES("form.health.intolerances", "Intolerances"),
  MEDICAL("form.health.medical", "Medically relevant notes"),
  COLD_ISSUES("form.health.coldIssues", "Known complaints in cold or under strain"),
  HOT_DRINKS("form.health.hotDrinks", "Preferred hot drinks"),
  SHARE_PROVISIONS("form.health.shareProvisions",
      "I am willing to share provisions and meals with the group."),
  WHY("form.motivation.why", "Why this training?"),
  TAKEAWAY("form.motivation.takeaway", "What would you like to take away?"),
  PLANS("form.motivation.plans", "Concrete plans or goals"),
  QUESTIONS("form.questions.questions", "Questions for SkadiSquad"),
  PRIVACY("form.consent.privacy.short", "Privacy notice accepted");

  private final String key;
  private final String fallback;

  FormField(String key, String fallback) {
    this.key = key;
    this.fallback = fallback;
  }

  public String label() {
    return I18n.tr(key, fallback);
  }
}
