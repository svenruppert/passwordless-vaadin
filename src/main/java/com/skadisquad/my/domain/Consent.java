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
 * Section "Einwilligung".
 *
 * @param privacyNoticeAccepted the applicant read the privacy notice and agrees
 *                              to be contacted by e-mail about the application
 * @param healthDataConsent     explicit consent (Art. 9 (2) (a) GDPR) to the
 *                              processing of the voluntary health data
 */
public record Consent(boolean privacyNoticeAccepted, boolean healthDataConsent) implements Serializable {

  public static final Consent NONE = new Consent(false, false);
}
