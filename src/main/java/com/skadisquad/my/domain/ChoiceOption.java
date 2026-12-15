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

/**
 * A fixed answer of a select or radio group on the application form.
 *
 * <p>Every option keeps the value the public website's form used
 * ({@link #websiteValue()}) so answers stay comparable with applications
 * that still arrive the old way. The visible label is translated through
 * {@link #i18nKey()}; {@link #englishLabel()} is the inline fallback.
 */
public interface ChoiceOption {

  /** Constant name, provided by {@link Enum#name()}. */
  String name();

  /** The value the website's form submitted for this option. */
  String websiteValue();

  /** English label, used as i18n fallback. */
  String englishLabel();

  /** Translation key, e.g. {@code option.Diet.VEGAN}. */
  default String i18nKey() {
    return "option." + getClass().getSimpleName() + "." + name();
  }
}
