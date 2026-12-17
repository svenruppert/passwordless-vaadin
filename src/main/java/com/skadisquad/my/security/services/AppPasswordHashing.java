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
package com.skadisquad.my.security.services;

import eu.jsentinel.jcustos.credential.password.PasswordHashingService;
import eu.jsentinel.jcustos.credential.password.bouncycastle.BouncyCastleHashingServices;
import eu.jsentinel.jcustos.credential.password.limiter.KdfExecutionLimiter;
import eu.jsentinel.jcustos.credential.password.limiter.KdfResourceBudget;
import eu.jsentinel.jcustos.credential.password.limiter.SemaphoreKdfExecutionLimiter;

import java.time.Duration;

/**
 * The Argon2id pipelines of the application and the one KDF limiter they share.
 *
 * <p>Login, registration, the admin's "create user" and the first-admin setup derive
 * Argon2id hashes of about 80 MiB each. {@code BouncyCastleHashingServices.modern()} gives
 * every pipeline its own limiter with half of the heap as budget, so three pipelines could
 * together claim more memory than the heap has. All pipelines built here share one limiter:
 * at most {@value #MAX_CONCURRENT_DERIVATIONS} derivations run at a time across the whole
 * application, which fits a 512 MiB heap; a further one waits up to {@link #MAX_WAIT} and is
 * then refused.
 */
public final class AppPasswordHashing {

  /** Concurrent Argon2id derivations across all pipelines. */
  public static final int MAX_CONCURRENT_DERIVATIONS = 3;
  /** How long a derivation waits for a permit before it is refused. */
  public static final Duration MAX_WAIT = Duration.ofMillis(250);

  private static final KdfResourceBudget BUDGET =
      new KdfResourceBudget(MAX_CONCURRENT_DERIVATIONS, MAX_WAIT);
  private static final KdfExecutionLimiter LIMITER = new SemaphoreKdfExecutionLimiter(BUDGET);

  private AppPasswordHashing() {
  }

  /** A modern (Argon2id) pipeline under the reference policy and the shared limiter. */
  public static PasswordHashingService modern() {
    return BouncyCastleHashingServices.modern(BouncyCastleHashingServices.modernPolicy(), LIMITER);
  }

  /** The budget of the shared limiter (an immutable record). */
  public static KdfResourceBudget budget() {
    return BUDGET;
  }
}
