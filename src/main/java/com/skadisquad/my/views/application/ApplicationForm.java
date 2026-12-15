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
import com.skadisquad.my.domain.ChoiceOption;
import com.skadisquad.my.domain.Consent;
import com.skadisquad.my.domain.Contact;
import com.skadisquad.my.domain.Diet;
import com.skadisquad.my.domain.Endurance;
import com.skadisquad.my.domain.Experience;
import com.skadisquad.my.domain.Format;
import com.skadisquad.my.domain.HealthAndProvisions;
import com.skadisquad.my.domain.Motivation;
import com.skadisquad.my.domain.OutdoorCooking;
import com.skadisquad.my.domain.OutdoorExperience;
import com.skadisquad.my.domain.PhysicalSelfAssessment;
import com.skadisquad.my.domain.Scope;
import com.skadisquad.my.domain.SectionState;
import com.skadisquad.my.domain.Strength;
import com.skadisquad.my.domain.WinterExperience;
import com.skadisquad.my.i18n.I18n;
import com.skadisquad.my.views.ui.Sq;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Composite;
import com.vaadin.flow.component.HasValue;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The application form with the sections and fields of the website's form
 * (layouts/anfrage). Each section is a collapsible row showing title, the
 * fields it asks for and its fill state — the overview list of the
 * "MyApplication" mockup — and opens to the fields.
 *
 * <p>The form is a plain editor: {@link #setValue} / {@link #getValue}
 * convert from and to the immutable {@link ApplicationContent}; listeners
 * added with {@link #addChangeListener} hear about every user change.
 */
public class ApplicationForm extends Composite<Div> {

  public static final int TEXT_MAX_LENGTH = 4000;
  public static final int LINE_MAX_LENGTH = 200;

  // Contact
  final TextField name = textField(FormField.NAME);
  final EmailField email = new EmailField(FormField.EMAIL.label());
  final TextField residence = textField(FormField.RESIDENCE);
  // Scope
  final TextField timeframe = textField(FormField.TIMEFRAME);
  final Select<Format> format = select(FormField.FORMAT, Format.values());
  final IntegerField groupSize = new IntegerField(FormField.GROUP_SIZE.label());
  // Experience
  final Select<OutdoorExperience> outdoor = select(FormField.OUTDOOR, OutdoorExperience.values());
  final Select<WinterExperience> winter = select(FormField.WINTER, WinterExperience.values());
  final Select<OutdoorCooking> cooking = select(FormField.COOKING, OutdoorCooking.values());
  final TextField coldNights = textField(FormField.COLD_NIGHTS);
  // Body
  final Select<Endurance> endurance = select(FormField.ENDURANCE, Endurance.values());
  final Select<Strength> strength = select(FormField.STRENGTH, Strength.values());
  final TextArea limits = textArea(FormField.LIMITS);
  // Health
  final Checkbox healthConsent = new Checkbox();
  final Select<Diet> diet = select(FormField.DIET, Diet.values());
  final TextArea allergies = textArea(FormField.ALLERGIES);
  final TextArea intolerances = textArea(FormField.INTOLERANCES);
  final TextArea medical = textArea(FormField.MEDICAL);
  final TextArea coldIssues = textArea(FormField.COLD_ISSUES);
  final TextField hotDrinks = textField(FormField.HOT_DRINKS);
  final Checkbox shareProvisions = new Checkbox(FormField.SHARE_PROVISIONS.label());
  // Motivation
  final TextArea why = textArea(FormField.WHY);
  final TextArea takeaway = textArea(FormField.TAKEAWAY);
  final TextArea plans = textArea(FormField.PLANS);
  // Questions
  final TextArea questions = textArea(FormField.QUESTIONS);
  // Consent
  final Checkbox privacy = new Checkbox();

  private final Map<ApplicationSection, Details> sections = new EnumMap<>(ApplicationSection.class);
  private final Map<ApplicationSection, Span> stateLabels = new EnumMap<>(ApplicationSection.class);
  private final List<Runnable> changeListeners = new ArrayList<>();
  private final List<HasValue<?, ?>> allFields = new ArrayList<>();
  private boolean loading;

  public ApplicationForm() {
    getContent().addClassName("sq-form");
    configureFields();

    section(ApplicationSection.CONTACT, name, email, residence);
    section(ApplicationSection.SCOPE, timeframe, format, groupSize);
    section(ApplicationSection.EXPERIENCE, outdoor, winter, cooking, coldNights);
    section(ApplicationSection.BODY, endurance, strength, limits);
    section(ApplicationSection.HEALTH,
        Sq.muted(I18n.tr("form.health.intro",
            "Everything in this section is voluntary. Health data is only visible to the "
                + "team and only stored with your explicit consent.")),
        healthConsent, diet, allergies, intolerances, medical, coldIssues, hotDrinks,
        shareProvisions);
    section(ApplicationSection.MOTIVATION, why, takeaway, plans);
    section(ApplicationSection.QUESTIONS, questions);
    section(ApplicationSection.CONSENT, privacy,
        Sq.muted(I18n.tr("form.consent.hint",
            "Your answers are used exclusively to process your application.")));

    for (HasValue<?, ?> field : List.<HasValue<?, ?>>of(name, email, residence, timeframe,
        format, groupSize, outdoor, winter, cooking, coldNights, endurance, strength, limits,
        healthConsent, diet, allergies, intolerances, medical, coldIssues, hotDrinks,
        shareProvisions, why, takeaway, plans, questions, privacy)) {
      allFields.add(field);
      field.addValueChangeListener(e -> {
        if (!loading && e.isFromClient()) {
          changed();
        }
      });
    }
    format.addValueChangeListener(e -> updateEnabledStates());
    healthConsent.addValueChangeListener(e -> {
      if (!loading && !Boolean.TRUE.equals(e.getValue())) {
        clearHealthData();
      }
      updateEnabledStates();
    });
    updateEnabledStates();
    refreshStates();
  }

  // ── Public API ─────────────────────────────────────────────────

  public void addChangeListener(Runnable listener) {
    changeListeners.add(listener);
  }

  public void setValue(ApplicationContent content) {
    loading = true;
    try {
      name.setValue(content.contact().name());
      email.setValue(content.contact().email());
      residence.setValue(content.contact().residence());
      timeframe.setValue(content.scope().timeframe());
      format.setValue(content.scope().format());
      groupSize.setValue(content.scope().groupSize());
      outdoor.setValue(content.experience().outdoor());
      winter.setValue(content.experience().winter());
      cooking.setValue(content.experience().cooking());
      coldNights.setValue(content.experience().coldNights());
      endurance.setValue(content.body().endurance());
      strength.setValue(content.body().strength());
      limits.setValue(content.body().limits());
      healthConsent.setValue(content.consent().healthDataConsent());
      HealthAndProvisions health = content.health();
      diet.setValue(health.diet());
      allergies.setValue(health.allergies());
      intolerances.setValue(health.intolerances());
      medical.setValue(health.medicalNotes());
      coldIssues.setValue(health.coldOrStrainIssues());
      hotDrinks.setValue(health.hotDrinks());
      shareProvisions.setValue(health.sharesProvisions());
      why.setValue(content.motivation().why());
      takeaway.setValue(content.motivation().takeaway());
      plans.setValue(content.motivation().plans());
      questions.setValue(content.openQuestions());
      privacy.setValue(content.consent().privacyNoticeAccepted());
    } finally {
      loading = false;
    }
    updateEnabledStates();
    refreshStates();
  }

  public ApplicationContent getValue() {
    Format chosenFormat = format.getValue();
    return new ApplicationContent(
        new Contact(name.getValue().strip(), email.getValue().strip(), residence.getValue()),
        new Scope(timeframe.getValue(), chosenFormat,
            chosenFormat == Format.GROUP ? groupSize.getValue() : null),
        new Experience(outdoor.getValue(), winter.getValue(), cooking.getValue(),
            coldNights.getValue()),
        new PhysicalSelfAssessment(endurance.getValue(), strength.getValue(), limits.getValue()),
        new HealthAndProvisions(diet.getValue(), allergies.getValue(), intolerances.getValue(),
            medical.getValue(), coldIssues.getValue(), hotDrinks.getValue(),
            Boolean.TRUE.equals(shareProvisions.getValue())),
        new Motivation(why.getValue(), takeaway.getValue(), plans.getValue()),
        questions.getValue(),
        new Consent(Boolean.TRUE.equals(privacy.getValue()),
            Boolean.TRUE.equals(healthConsent.getValue()))).normalized();
  }

  public void setReadOnly(boolean readOnly) {
    allFields.forEach(field -> field.setReadOnly(readOnly));
    getContent().getElement().setAttribute("readonly", readOnly);
  }

  /** Recomputes the fill state shown in every section row. */
  public void refreshStates() {
    ApplicationContent content = getValue();
    for (ApplicationSection section : ApplicationSection.values()) {
      SectionState state = content.state(section);
      Span label = stateLabels.get(section);
      label.setText(ApplicationTexts.state(state));
      label.getElement().setAttribute("data-state", state.name().toLowerCase(java.util.Locale.ROOT));
    }
  }

  /** Opens the first section that still blocks submitting; returns it, if any. */
  public java.util.Optional<ApplicationSection> openFirstIncomplete() {
    ApplicationContent content = getValue();
    for (ApplicationSection section : ApplicationSection.values()) {
      if (!section.optional() && content.state(section) != SectionState.COMPLETE) {
        sections.get(section).setOpened(true);
        return java.util.Optional.of(section);
      }
    }
    return java.util.Optional.empty();
  }

  public Details section(ApplicationSection section) {
    return sections.get(section);
  }

  // ── Building ───────────────────────────────────────────────────

  private void configureFields() {
    name.setRequiredIndicatorVisible(true);
    name.setMaxLength(LINE_MAX_LENGTH);
    email.setRequiredIndicatorVisible(true);
    email.setMaxLength(LINE_MAX_LENGTH);
    residence.setHelperText(I18n.tr("form.contact.residence.helper",
        "optional, makes planning the journey easier"));
    timeframe.setRequiredIndicatorVisible(true);
    timeframe.setPlaceholder(I18n.tr("form.scope.timeframe.placeholder",
        "e.g. February to March 2027"));
    format.setRequiredIndicatorVisible(true);
    groupSize.setMin(1);
    groupSize.setMax(ApplicationContent.MAX_GROUP_SIZE);
    groupSize.setStepButtonsVisible(true);
    groupSize.setHelperText(I18n.tr("form.scope.groupSize.helper", "for an existing group"));
    outdoor.setRequiredIndicatorVisible(true);
    winter.setRequiredIndicatorVisible(true);
    cooking.setRequiredIndicatorVisible(true);
    coldNights.setPlaceholder(I18n.tr("form.experience.coldNights.placeholder",
        "e.g. about 10 nights below 0 °C"));
    endurance.setRequiredIndicatorVisible(true);
    strength.setRequiredIndicatorVisible(true);
    healthConsent.setLabel(I18n.tr("form.health.consent",
        "I explicitly consent to my voluntary health data (allergies, intolerances, medical "
            + "notes, complaints in cold or under strain) being processed to handle my "
            + "application and to plan the training safely (Art. 9 (2) (a) GDPR). I can "
            + "withdraw this consent at any time; my health data is then deleted."));
    hotDrinks.setPlaceholder(I18n.tr("form.health.hotDrinks.placeholder",
        "e.g. black tea, coffee, broth"));
    why.setRequiredIndicatorVisible(true);
    plans.setPlaceholder(I18n.tr("form.motivation.plans.placeholder",
        "e.g. your own winter tour, an expedition, preparing for …"));
    privacy.setLabelComponent(new Span(
        new Span(I18n.tr("form.consent.privacy.before", "I have read the") + " "),
        Sq.external(I18n.tr("form.consent.privacy.link", "privacy notice"), Sq.PRIVACY_URL),
        new Span(I18n.tr("form.consent.privacy.after",
            " and agree to be contacted by e-mail about my application."))));
  }

  private void section(ApplicationSection section, Component... content) {
    Span title = new Span(ApplicationTexts.sectionTitle(section));
    title.addClassName("sq-section__title");
    Span fields = new Span(ApplicationTexts.sectionFields(section));
    fields.addClassName("sq-section__fields");
    Span state = new Span();
    state.addClassName("sq-section__state");
    stateLabels.put(section, state);
    Div summaryText = new Div(title, fields);
    summaryText.addClassName("sq-section__text");
    Div summary = new Div(summaryText, state);
    summary.addClassName("sq-section__summary");

    Div body = new Div(content);
    body.addClassName("sq-section__body");

    Details details = new Details(summary, body);
    details.addClassName("sq-section");
    details.getElement().setAttribute("data-section", section.name().toLowerCase(java.util.Locale.ROOT));
    sections.put(section, details);
    getContent().add(details);
  }

  private void changed() {
    refreshStates();
    changeListeners.forEach(Runnable::run);
  }

  private void updateEnabledStates() {
    boolean group = format.getValue() == Format.GROUP;
    groupSize.setEnabled(group);
    boolean consented = Boolean.TRUE.equals(healthConsent.getValue());
    for (TextArea healthField : List.of(allergies, intolerances, medical, coldIssues)) {
      healthField.setEnabled(consented);
    }
  }

  private void clearHealthData() {
    boolean wasLoading = loading;
    loading = true;
    try {
      allergies.clear();
      intolerances.clear();
      medical.clear();
      coldIssues.clear();
    } finally {
      loading = wasLoading;
    }
  }

  private static TextField textField(FormField field) {
    TextField textField = new TextField(field.label());
    textField.setMaxLength(LINE_MAX_LENGTH);
    return textField;
  }

  private static TextArea textArea(FormField field) {
    TextArea area = new TextArea(field.label());
    area.setMaxLength(TEXT_MAX_LENGTH);
    return area;
  }

  private static <T extends ChoiceOption> Select<T> select(FormField field, T[] options) {
    Select<T> select = new Select<>();
    select.setLabel(field.label());
    select.setItems(options);
    select.setEmptySelectionAllowed(true);
    String empty = I18n.tr("form.select.empty", "Please choose");
    select.setEmptySelectionCaption(empty);
    select.setPlaceholder(empty);
    select.setItemLabelGenerator(option -> option == null ? empty : ApplicationTexts.option(option));
    return select;
  }
}
