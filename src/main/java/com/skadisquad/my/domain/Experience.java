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

/** Section "Erfahrung": outdoor, winter and cooking experience, nights in the cold. */
public record Experience(OutdoorExperience outdoor,
                         WinterExperience winter,
                         OutdoorCooking cooking,
                         String coldNights) implements Serializable {

  public static final Experience EMPTY = new Experience(null, null, null, "");

  public Experience {
    coldNights = Texts.orEmpty(coldNights);
  }
}
