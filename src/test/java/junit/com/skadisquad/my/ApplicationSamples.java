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

package junit.com.skadisquad.my;

import com.skadisquad.my.domain.ApplicationContent;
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
import com.skadisquad.my.domain.Strength;
import com.skadisquad.my.domain.WinterExperience;

/** Ready-made application contents for tests. */
public final class ApplicationSamples {

  private ApplicationSamples() {
  }

  /** Every required answer given, privacy accepted, no health data. */
  public static ApplicationContent complete(String name, String email) {
    return new ApplicationContent(
        new Contact(name, email, "Kassel"),
        new Scope("February 2027", Format.SOLO, null),
        new Experience(OutdoorExperience.MULTI_DAY_TOURS, WinterExperience.DAY_TOURS_IN_FROST,
            OutdoorCooking.SIMPLE_MEALS, "about 5"),
        new PhysicalSelfAssessment(Endurance.SOLID, Strength.BODYWEIGHT, ""),
        new HealthAndProvisions(Diet.VEGETARIAN, "", "", "", "", "tea", true),
        new Motivation("I want to learn to live in the cold.", "", ""),
        "",
        new Consent(true, false));
  }

  /** {@link #complete} plus health data with explicit consent. */
  public static ApplicationContent completeWithHealthData(String name, String email) {
    ApplicationContent base = complete(name, email);
    return new ApplicationContent(base.contact(), base.scope(), base.experience(), base.body(),
        new HealthAndProvisions(Diet.VEGAN, "hazelnuts", "", "asthma", "", "coffee", false),
        base.motivation(), base.openQuestions(), new Consent(true, true));
  }
}
