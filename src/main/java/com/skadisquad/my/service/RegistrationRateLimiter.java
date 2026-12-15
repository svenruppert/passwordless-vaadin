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
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Sliding-window limit for registration attempts per client address. Kept
 * in memory on purpose: it only has to slow down scripted sign-ups, a
 * restart may forget it.
 */
public final class RegistrationRateLimiter {

  public static final int DEFAULT_MAX_ATTEMPTS = 10;
  public static final Duration DEFAULT_WINDOW = Duration.ofHours(1);

  private static final String UNKNOWN_ADDRESS = "unknown";

  private final int maxAttempts;
  private final Duration window;
  private final Clock clock;
  private final Map<String, Deque<Instant>> attempts = new ConcurrentHashMap<>();

  public RegistrationRateLimiter(int maxAttempts, Duration window, Clock clock) {
    if (maxAttempts < 1) {
      throw new IllegalArgumentException("maxAttempts must be >= 1");
    }
    this.maxAttempts = maxAttempts;
    this.window = Objects.requireNonNull(window, "window");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  public static RegistrationRateLimiter withDefaults() {
    return new RegistrationRateLimiter(DEFAULT_MAX_ATTEMPTS, DEFAULT_WINDOW, Clock.systemUTC());
  }

  /** Records an attempt; {@code false} when the address is over its limit. */
  public boolean tryAcquire(String clientAddress) {
    String key = clientAddress == null || clientAddress.isBlank() ? UNKNOWN_ADDRESS : clientAddress;
    Instant now = clock.instant();
    Instant horizon = now.minus(window);
    Deque<Instant> recent = attempts.computeIfAbsent(key, k -> new ArrayDeque<>());
    synchronized (recent) {
      while (!recent.isEmpty() && !recent.peekFirst().isAfter(horizon)) {
        recent.pollFirst();
      }
      if (recent.size() >= maxAttempts) {
        return false;
      }
      recent.addLast(now);
      return true;
    }
  }
}
