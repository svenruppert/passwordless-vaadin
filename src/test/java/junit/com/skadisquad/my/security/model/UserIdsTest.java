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
package junit.com.skadisquad.my.security.model;

import com.skadisquad.my.security.model.UserIds;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("UserIds — random, positive, collision-free account ids")
class UserIdsTest {

  @Test
  @DisplayName("ids are positive and do not repeat")
  void positiveAndDistinct() {
    Set<Long> seen = new HashSet<>();
    for (int i = 0; i < 1000; i++) {
      long id = UserIds.next(seen::contains);
      assertTrue(id > 0L);
      assertTrue(seen.add(id));
    }
  }

  @Test
  @DisplayName("a taken id is drawn again until a free one comes up")
  void retriesOnCollision() {
    AtomicInteger asked = new AtomicInteger();
    long id = UserIds.next(candidate -> asked.incrementAndGet() <= 3);
    assertTrue(id > 0L);
    assertEquals(4, asked.get(), "three taken ids, the fourth is free");
  }
}
