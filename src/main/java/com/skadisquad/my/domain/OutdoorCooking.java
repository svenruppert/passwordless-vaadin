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

/** Answer options for "OutdoorCooking", taken over from the website form. */
public enum OutdoorCooking implements ChoiceOption {
  NONE("keine", "None"),
  SIMPLE_MEALS("einfache Mahlzeiten auf Tour", "Simple meals on tour"),
  REGULAR("regelmäßiges Kochen unter Outdoor-Bedingungen", "Regular cooking in outdoor conditions"),
  COLD_COOKING("Erfahrung im Kochen bei Kälte", "Experience cooking in the cold");

  private final String websiteValue;
  private final String englishLabel;

  OutdoorCooking(String websiteValue, String englishLabel) {
    this.websiteValue = websiteValue;
    this.englishLabel = englishLabel;
  }

  @Override
  public String websiteValue() {
    return websiteValue;
  }

  @Override
  public String englishLabel() {
    return englishLabel;
  }
}
