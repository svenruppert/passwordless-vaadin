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
package junit.com.skadisquad.my.security.services;

import com.skadisquad.my.security.bootstrap.BootstrapWiring;
import com.skadisquad.my.security.model.PersistentUserDirectory;
import com.skadisquad.my.security.services.AppPasswordHashing;
import com.vaadin.browserless.BrowserlessTest;
import eu.jsentinel.jcustos.authorization.api.JCustosServiceResolver;
import eu.jsentinel.jcustos.credential.password.DefaultPasswordHashingService;
import eu.jsentinel.jcustos.credential.password.PasswordHashingService;
import eu.jsentinel.jcustos.credential.password.limiter.KdfResourceBudget;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * Runs as a Browserless test so the jCustos bootstrap has registered the hardening pipeline.
 */
@DisplayName("AppPasswordHashing — one KDF limiter for every Argon2id pipeline")
class AppPasswordHashingTest extends BrowserlessTest {

  @Test
  @DisplayName("the shared budget admits 3 derivations and waits 250 ms")
  void budget() {
    KdfResourceBudget budget = AppPasswordHashing.budget();
    assertEquals(3, budget.maxConcurrent());
    assertEquals(Duration.ofMillis(250), budget.maxWait());
  }

  @Test
  @DisplayName("two pipelines are distinct but share the limiter")
  void pipelinesShareTheLimiter() {
    PasswordHashingService first = AppPasswordHashing.modern();
    PasswordHashingService second = AppPasswordHashing.modern();
    assertNotSame(first, second);
    assertSame(budgetOf(first), budgetOf(second));
  }

  @Test
  @DisplayName("hardening extension, first-admin setup and user directory share the limiter")
  void allThreeSitesShareTheLimiter() {
    KdfResourceBudget shared = AppPasswordHashing.budget();
    assertSame(shared, budgetOf(JCustosServiceResolver.findCredentialHashingService()
        .orElseThrow()), "hardening extension");
    assertSame(shared, budgetOf(BootstrapWiring.instance().hashing()), "first-admin setup");
    assertSame(shared, budgetOf(new PersistentUserDirectory().hashingService()),
        "user directory (login, registration, create user)");
  }

  private static KdfResourceBudget budgetOf(PasswordHashingService service) {
    return assertInstanceOf(DefaultPasswordHashingService.class, service)
        .kdfBudgetReport().orElseThrow().budget();
  }
}
