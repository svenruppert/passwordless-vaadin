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

/**
 * Section "Verpflegung und Gesundheit". Every field is voluntary.
 *
 * <p>Allergies, intolerances, medical notes and complaints in cold or under
 * strain are health data (Art. 9 GDPR). They are only kept while the
 * applicant has given the explicit consent recorded in
 * {@link Consent#healthDataConsent()}; see
 * {@link ApplicationContent#normalized()}.
 */
public record HealthAndProvisions(Diet diet,
                                  String allergies,
                                  String intolerances,
                                  String medicalNotes,
                                  String coldOrStrainIssues,
                                  String hotDrinks,
                                  boolean sharesProvisions) implements Serializable {

  public static final HealthAndProvisions EMPTY =
      new HealthAndProvisions(null, "", "", "", "", "", false);

  public HealthAndProvisions {
    allergies = Texts.orEmpty(allergies);
    intolerances = Texts.orEmpty(intolerances);
    medicalNotes = Texts.orEmpty(medicalNotes);
    coldOrStrainIssues = Texts.orEmpty(coldOrStrainIssues);
    hotDrinks = Texts.orEmpty(hotDrinks);
  }

  /** {@code true} when at least one health-related field is filled in. */
  public boolean hasHealthData() {
    return Texts.filled(allergies)
        || Texts.filled(intolerances)
        || Texts.filled(medicalNotes)
        || Texts.filled(coldOrStrainIssues);
  }

  /** {@code true} when anything at all is filled in or ticked. */
  public boolean hasAnyAnswer() {
    return diet != null || hasHealthData() || Texts.filled(hotDrinks) || sharesProvisions;
  }

  /** The same answers with every health-related field removed. */
  public HealthAndProvisions withoutHealthData() {
    return new HealthAndProvisions(diet, "", "", "", "", hotDrinks, sharesProvisions);
  }
}
