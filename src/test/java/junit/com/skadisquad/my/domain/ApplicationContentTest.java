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

package junit.com.skadisquad.my.domain;

import com.skadisquad.my.domain.ApplicationContent;
import com.skadisquad.my.domain.ApplicationSection;
import com.skadisquad.my.domain.Consent;
import com.skadisquad.my.domain.Format;
import com.skadisquad.my.domain.HealthAndProvisions;
import com.skadisquad.my.domain.Scope;
import com.skadisquad.my.domain.SectionState;
import junit.com.skadisquad.my.ApplicationSamples;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("ApplicationContent — section states, submittable, health-data invariant")
class ApplicationContentTest {

  @Test
  @DisplayName("an empty form: required sections open, voluntary ones voluntary, not submittable")
  void emptyForm() {
    ApplicationContent empty = ApplicationContent.EMPTY;
    assertEquals(SectionState.OPEN, empty.state(ApplicationSection.CONTACT));
    assertEquals(SectionState.OPEN, empty.state(ApplicationSection.SCOPE));
    assertEquals(SectionState.VOLUNTARY, empty.state(ApplicationSection.HEALTH));
    assertEquals(SectionState.VOLUNTARY, empty.state(ApplicationSection.QUESTIONS));
    assertEquals(SectionState.OPEN, empty.state(ApplicationSection.CONSENT));
    assertFalse(empty.isSubmittable());
  }

  @Test
  @DisplayName("registration prefill starts the contact section")
  void prefillStartsContact() {
    ApplicationContent content = ApplicationContent.startingWith("Finn", "finn@example.org");
    assertEquals(SectionState.COMPLETE, content.state(ApplicationSection.CONTACT));
    assertEquals(SectionState.OPEN, content.state(ApplicationSection.EXPERIENCE));
  }

  @Test
  @DisplayName("an implausible e-mail keeps the contact section at 'started'")
  void implausibleEmail() {
    ApplicationContent content = ApplicationContent.startingWith("Finn", "finn-at-example");
    assertEquals(SectionState.STARTED, content.state(ApplicationSection.CONTACT));
  }

  @Test
  @DisplayName("a complete form is submittable; without privacy consent it is not")
  void completeIsSubmittable() {
    ApplicationContent complete = ApplicationSamples.complete("Finn", "finn@example.org");
    assertTrue(complete.isSubmittable());
    ApplicationContent noConsent = new ApplicationContent(complete.contact(), complete.scope(),
        complete.experience(), complete.body(), complete.health(), complete.motivation(),
        "", new Consent(false, false));
    assertFalse(noConsent.isSubmittable());
    assertEquals(SectionState.OPEN, noConsent.state(ApplicationSection.CONSENT));
  }

  @Test
  @DisplayName("a group needs a group size between 1 and 20")
  void groupNeedsSize() {
    ApplicationContent complete = ApplicationSamples.complete("Finn", "finn@example.org");
    ApplicationContent group = withScope(complete, new Scope("March", Format.GROUP, null));
    assertEquals(SectionState.STARTED, group.state(ApplicationSection.SCOPE));
    assertFalse(group.isSubmittable());
    assertEquals(SectionState.COMPLETE,
        withScope(complete, new Scope("March", Format.GROUP, 3)).state(ApplicationSection.SCOPE));
    assertEquals(SectionState.STARTED,
        withScope(complete, new Scope("March", Format.GROUP, 21)).state(ApplicationSection.SCOPE));
  }

  @Test
  @DisplayName("health data without explicit consent is removed by normalized()")
  void healthDataNeedsConsent() {
    ApplicationContent withHealth =
        ApplicationSamples.completeWithHealthData("Finn", "finn@example.org");
    assertEquals(withHealth, withHealth.normalized(), "consented health data stays");

    ApplicationContent revoked = new ApplicationContent(withHealth.contact(), withHealth.scope(),
        withHealth.experience(), withHealth.body(), withHealth.health(), withHealth.motivation(),
        "", new Consent(true, false));
    HealthAndProvisions stripped = revoked.normalized().health();
    assertFalse(stripped.hasHealthData());
    assertEquals("", stripped.allergies());
    assertEquals("", stripped.medicalNotes());
    assertEquals(withHealth.health().diet(), stripped.diet(), "diet is no health data");
    assertEquals("coffee", stripped.hotDrinks());
  }

  private static ApplicationContent withScope(ApplicationContent base, Scope scope) {
    return new ApplicationContent(base.contact(), scope, base.experience(), base.body(),
        base.health(), base.motivation(), base.openQuestions(), base.consent());
  }
}
