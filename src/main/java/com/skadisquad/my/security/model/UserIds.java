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
package com.skadisquad.my.security.model;

import java.security.SecureRandom;
import java.util.function.LongPredicate;

/**
 * Allocates account ids. An id is random, not the successor of the highest
 * one: a sequence hands the id of a deleted newest account to the next
 * registration, and sessions, audit entries or decisions recorded under the
 * old account would then point at a stranger. 63 random bits make a repeat
 * practically impossible, so deleted ids need not be remembered.
 */
public final class UserIds {

  private static final SecureRandom RANDOM = new SecureRandom();

  private UserIds() {
  }

  /** A random positive id for which {@code taken} is {@code false}. */
  public static long next(LongPredicate taken) {
    long id;
    do {
      id = RANDOM.nextLong() & Long.MAX_VALUE;
    } while (id == 0L || taken.test(id));
    return id;
  }

  /** A random positive id that no account of {@code directory} has yet. */
  public static long next(UserDirectory directory) {
    return next(candidate -> directory.findById(candidate).isPresent());
  }
}
