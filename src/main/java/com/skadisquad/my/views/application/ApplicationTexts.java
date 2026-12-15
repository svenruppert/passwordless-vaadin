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
import com.skadisquad.my.domain.ApplicationSection;
import com.skadisquad.my.domain.ApplicationStatus;
import com.skadisquad.my.domain.ChoiceOption;
import com.skadisquad.my.domain.Format;
import com.skadisquad.my.domain.Scope;
import com.skadisquad.my.domain.SectionState;
import com.skadisquad.my.i18n.I18n;
import com.vaadin.flow.component.UI;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Locale;

/** Translated texts around applications: sections, states, statuses, options, dates. */
public final class ApplicationTexts {

  /** SkadiSquad is run from Germany; dates are shown in its time zone. */
  public static final ZoneId ZONE = ZoneId.of("Europe/Berlin");

  private ApplicationTexts() {
  }

  public static String sectionTitle(ApplicationSection section) {
    return switch (section) {
      case CONTACT -> I18n.tr("section.CONTACT.title", "Contact");
      case SCOPE -> I18n.tr("section.SCOPE.title", "Scope");
      case EXPERIENCE -> I18n.tr("section.EXPERIENCE.title", "Experience");
      case BODY -> I18n.tr("section.BODY.title", "Physical self-assessment");
      case HEALTH -> I18n.tr("section.HEALTH.title", "Food and health");
      case MOTIVATION -> I18n.tr("section.MOTIVATION.title", "Motivation");
      case QUESTIONS -> I18n.tr("section.QUESTIONS.title", "Open questions");
      case CONSENT -> I18n.tr("section.CONSENT.title", "Consent");
    };
  }

  public static String sectionFields(ApplicationSection section) {
    return switch (section) {
      case CONTACT -> I18n.tr("section.CONTACT.fields", "Name, e-mail, place of residence");
      case SCOPE -> I18n.tr("section.SCOPE.fields", "Time frame, individually or as a group");
      case EXPERIENCE -> I18n.tr("section.EXPERIENCE.fields",
          "Outdoors, in winter, cooking, nights in the cold");
      case BODY -> I18n.tr("section.BODY.fields", "Endurance, strength, known limits");
      case HEALTH -> I18n.tr("section.HEALTH.fields",
          "Diet, allergies, notes – voluntary");
      case MOTIVATION -> I18n.tr("section.MOTIVATION.fields", "Why, what to take away, goals");
      case QUESTIONS -> I18n.tr("section.QUESTIONS.fields", "Anything you would like to ask us");
      case CONSENT -> I18n.tr("section.CONSENT.fields", "Privacy notice, processing of your answers");
    };
  }

  public static String state(SectionState state) {
    return switch (state) {
      case COMPLETE -> I18n.tr("section.state.complete", "complete");
      case STARTED -> I18n.tr("section.state.started", "started");
      case OPEN -> I18n.tr("section.state.open", "open");
      case VOLUNTARY -> I18n.tr("section.state.voluntary", "voluntary");
    };
  }

  public static String status(ApplicationStatus status) {
    return switch (status) {
      case DRAFT -> I18n.tr("status.DRAFT", "Draft");
      case SUBMITTED -> I18n.tr("status.SUBMITTED", "Submitted");
      case IN_REVIEW -> I18n.tr("status.IN_REVIEW", "In review");
      case ACCEPTED -> I18n.tr("status.ACCEPTED", "Accepted");
      case REJECTED -> I18n.tr("status.REJECTED", "Declined");
    };
  }

  public static String option(ChoiceOption option) {
    return option == null ? "–" : I18n.tr(option.i18nKey(), option.englishLabel());
  }

  /** "einzeln", "Gruppe · 3" or "offen", as in the team list. */
  public static String formatShort(Scope scope) {
    Format format = scope.format();
    if (format == null) {
      return "–";
    }
    return switch (format) {
      case SOLO -> I18n.tr("format.short.SOLO", "individual");
      case GROUP -> I18n.tr("format.short.GROUP", "group · {0}",
          scope.groupSize() == null ? "?" : scope.groupSize());
      case OPEN -> I18n.tr("format.short.OPEN", "open group");
    };
  }

  public static String yesNo(boolean value) {
    return value ? I18n.tr("common.yes", "yes") : I18n.tr("common.no", "no");
  }

  public static String healthShort(Application application) {
    return application.content().health().hasHealthData()
        ? I18n.tr("team.health.present", "Information given")
        : I18n.tr("team.health.none", "No information");
  }

  public static String date(Instant instant) {
    if (instant == null) {
      return "–";
    }
    return DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
        .withLocale(locale()).withZone(ZONE).format(instant);
  }

  public static String dateTime(Instant instant) {
    if (instant == null) {
      return "–";
    }
    return DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
        .withLocale(locale()).withZone(ZONE).format(instant);
  }

  private static Locale locale() {
    UI ui = UI.getCurrent();
    return ui != null && ui.getLocale() != null ? ui.getLocale() : Locale.GERMAN;
  }
}
