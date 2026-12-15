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

package com.skadisquad.my.domain;

import java.io.Serializable;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/** Everything the applicant writes, grouped by the sections of the form. */
public record ApplicationContent(Contact contact,
                                 Scope scope,
                                 Experience experience,
                                 PhysicalSelfAssessment body,
                                 HealthAndProvisions health,
                                 Motivation motivation,
                                 String openQuestions,
                                 Consent consent) implements Serializable {

  public static final ApplicationContent EMPTY = new ApplicationContent(
      Contact.EMPTY, Scope.EMPTY, Experience.EMPTY, PhysicalSelfAssessment.EMPTY,
      HealthAndProvisions.EMPTY, Motivation.EMPTY, "", Consent.NONE);

  public static final int MAX_GROUP_SIZE = 20;

  public ApplicationContent {
    contact = Objects.requireNonNullElse(contact, Contact.EMPTY);
    scope = Objects.requireNonNullElse(scope, Scope.EMPTY);
    experience = Objects.requireNonNullElse(experience, Experience.EMPTY);
    body = Objects.requireNonNullElse(body, PhysicalSelfAssessment.EMPTY);
    health = Objects.requireNonNullElse(health, HealthAndProvisions.EMPTY);
    motivation = Objects.requireNonNullElse(motivation, Motivation.EMPTY);
    openQuestions = Texts.orEmpty(openQuestions);
    consent = Objects.requireNonNullElse(consent, Consent.NONE);
  }

  /** A fresh, empty form with the contact data known from registration. */
  public static ApplicationContent startingWith(String name, String email) {
    return new ApplicationContent(new Contact(name, email, ""), null, null, null,
        null, null, "", null);
  }

  /**
   * Enforces the data-protection invariant: without explicit consent there is
   * no health data. Every content the service stores goes through here.
   */
  public ApplicationContent normalized() {
    if (consent.healthDataConsent() || !health.hasHealthData()) {
      return this;
    }
    return new ApplicationContent(contact, scope, experience, body,
        health.withoutHealthData(), motivation, openQuestions, consent);
  }

  /** Fill state of one section. */
  public SectionState state(ApplicationSection section) {
    return switch (section) {
      case CONTACT -> required(
          Texts.filled(contact.name()), Contact.isPlausibleEmail(contact.email()))
          .orStarted(Texts.filled(contact.email()) || Texts.filled(contact.residence()));
      case SCOPE -> (scope.isGroup()
          ? required(Texts.filled(scope.timeframe()), true, validGroupSize(scope.groupSize()))
          : required(Texts.filled(scope.timeframe()), scope.format() != null))
          .orStarted(false);
      case EXPERIENCE -> required(
          experience.outdoor() != null, experience.winter() != null, experience.cooking() != null)
          .orStarted(Texts.filled(experience.coldNights()));
      case BODY -> required(body.endurance() != null, body.strength() != null)
          .orStarted(Texts.filled(body.limits()));
      case HEALTH -> health.hasAnyAnswer() ? SectionState.COMPLETE : SectionState.VOLUNTARY;
      case MOTIVATION -> required(Texts.filled(motivation.why()))
          .orStarted(Texts.filled(motivation.takeaway()) || Texts.filled(motivation.plans()));
      case QUESTIONS -> Texts.filled(openQuestions) ? SectionState.COMPLETE : SectionState.VOLUNTARY;
      case CONSENT -> consent.privacyNoticeAccepted() ? SectionState.COMPLETE : SectionState.OPEN;
    };
  }

  /** Fill state of every section, in form order. */
  public Map<ApplicationSection, SectionState> states() {
    Map<ApplicationSection, SectionState> states = new EnumMap<>(ApplicationSection.class);
    for (ApplicationSection section : ApplicationSection.values()) {
      states.put(section, state(section));
    }
    return states;
  }

  /** {@code true} when every required section is complete. */
  public boolean isSubmittable() {
    return Arrays.stream(ApplicationSection.values())
        .filter(section -> !section.optional())
        .allMatch(section -> state(section) == SectionState.COMPLETE);
  }

  public static boolean validGroupSize(Integer size) {
    return size != null && size >= 1 && size <= MAX_GROUP_SIZE;
  }

  private static Requirement required(boolean... answers) {
    return new Requirement(answers);
  }

  /** Counts given answers of a section and turns them into a state. */
  private record Requirement(boolean[] answers) {

    SectionState orStarted(boolean optionalAnswerGiven) {
      int given = 0;
      for (boolean answer : answers) {
        if (answer) {
          given++;
        }
      }
      if (given == answers.length) {
        return SectionState.COMPLETE;
      }
      return given > 0 || optionalAnswerGiven ? SectionState.STARTED : SectionState.OPEN;
    }
  }
}
