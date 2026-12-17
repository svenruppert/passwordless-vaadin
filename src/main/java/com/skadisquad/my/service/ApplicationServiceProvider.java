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

package com.skadisquad.my.service;

import java.time.Clock;
import java.util.Objects;

/**
 * Process-wide access to the {@link ApplicationService}, analogous to
 * {@code UserDirectoryProvider}. Production uses the Eclipse-Store backed
 * repository; tests swap in their own instance with {@link #set}.
 */
public final class ApplicationServiceProvider {

  private static volatile ApplicationService override;

  private ApplicationServiceProvider() {
  }

  private static final class Holder {
    static final ApplicationService INSTANCE = new ApplicationService(
        new EclipseStoreApplicationRepository(), Clock.systemUTC(),
        AccessGuard.signedInSubject());
  }

  public static ApplicationService service() {
    ApplicationService swap = override;
    return swap != null ? swap : Holder.INSTANCE;
  }

  public static void set(ApplicationService replacement) {
    override = Objects.requireNonNull(replacement, "replacement");
  }

  public static void reset() {
    override = null;
  }
}
