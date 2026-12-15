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

package junit.com.skadisquad.my.service;

import com.skadisquad.my.domain.Application;
import com.skadisquad.my.domain.ApplicationStatus;
import com.skadisquad.my.security.model.AppUser;
import com.skadisquad.my.security.model.EclipseStoreUserDirectoryPersistence;
import com.skadisquad.my.security.model.StoredUser;
import com.skadisquad.my.security.roles.AuthorizationRole;
import com.skadisquad.my.security.storage.AppDataRoot;
import com.skadisquad.my.service.ApplicationService;
import com.skadisquad.my.service.EclipseStoreApplicationRepository;
import junit.com.skadisquad.my.ApplicationSamples;
import org.eclipse.store.storage.embedded.types.EmbeddedStorage;
import org.eclipse.store.storage.embedded.types.EmbeddedStorageManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Clock;
import java.util.EnumSet;
import java.util.Map;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Applications are kept in the local Eclipse Store of the app (the
 * {@link AppDataRoot}). These tests open a real store on a temp directory,
 * shut it down and reopen it — no mocks.
 */
@DisplayName("EclipseStoreApplicationRepository — applications survive a restart")
class EclipseStoreApplicationRepositoryTest {

  @Test
  @DisplayName("draft and submitted applications are read back after a restart")
  void draftsAndSubmissionsSurviveRestart(@TempDir Path dir) {
    withStore(dir, manager -> {
      ApplicationService service = service(manager);
      service.openOrCreate(1L, "Draft", "draft@example.org");
      service.saveDraft(1L, ApplicationSamples.completeWithHealthData("Draft", "draft@example.org"))
          .getOrThrow();
      service.openOrCreate(2L, "Sent", "sent@example.org");
      service.submit(2L, ApplicationSamples.complete("Sent", "sent@example.org")).getOrThrow();
    });

    withStore(dir, manager -> {
      ApplicationService service = service(manager);
      Application draft = service.findOwn(1L).orElseThrow();
      assertEquals(ApplicationStatus.DRAFT, draft.status());
      assertEquals(ApplicationSamples.completeWithHealthData("Draft", "draft@example.org"),
          draft.content());
      Application sent = service.findOwn(2L).orElseThrow();
      assertEquals(ApplicationStatus.SUBMITTED, sent.status());
      assertEquals("Sent", sent.content().contact().name());
    });
  }

  @Test
  @DisplayName("a deletion is stored: the application stays gone after a restart")
  void deletionSurvivesRestart(@TempDir Path dir) {
    withStore(dir, manager -> {
      ApplicationService service = service(manager);
      service.openOrCreate(1L, "Gone", "gone@example.org");
      service.openOrCreate(2L, "Stays", "stays@example.org");
      assertTrue(service.deleteOwn(1L));
    });
    withStore(dir, manager -> {
      ApplicationService service = service(manager);
      assertTrue(service.findOwn(1L).isEmpty());
      assertTrue(service.findOwn(2L).isPresent());
    });
  }

  @Test
  @DisplayName("users and applications share one root and both survive a restart")
  void usersAndApplicationsShareTheRoot(@TempDir Path dir) {
    AppUser finn = new AppUser(1L, "Finn", EnumSet.of(AuthorizationRole.APPLICANT));
    withStore(dir, manager -> {
      new EclipseStoreUserDirectoryPersistence(manager)
          .save(Map.of("finn@example.org", new StoredUser(finn, "$hash")));
      service(manager).openOrCreate(1L, "Finn", "finn@example.org");
    });
    withStore(dir, manager -> {
      assertInstanceOf(AppDataRoot.class, manager.root());
      assertEquals(finn,
          new EclipseStoreUserDirectoryPersistence(manager).load().get("finn@example.org").user());
      assertTrue(service(manager).findOwn(1L).isPresent());
    });
  }

  @Test
  @DisplayName("a store written by the template (user root only) is migrated, users are kept")
  void legacyRootIsMigrated(@TempDir Path dir) {
    AppUser admin = new AppUser(1L, "Admin", EnumSet.of(AuthorizationRole.ADMIN));
    withStore(dir, manager -> {
      EclipseStoreUserDirectoryPersistence.AppUsersRoot legacy =
          new EclipseStoreUserDirectoryPersistence.AppUsersRoot();
      legacy.users.put("admin", new StoredUser(admin, "$hash"));
      manager.setRoot(legacy);
      manager.storeRoot();
    });
    withStore(dir, manager -> {
      assertEquals(admin,
          new EclipseStoreUserDirectoryPersistence(manager).load().get("admin").user());
      service(manager).openOrCreate(2L, "Finn", "finn@example.org");
    });
    withStore(dir, manager -> {
      assertInstanceOf(AppDataRoot.class, manager.root());
      assertEquals(1, new EclipseStoreUserDirectoryPersistence(manager).load().size());
      assertTrue(service(manager).findOwn(2L).isPresent());
    });
  }

  private static ApplicationService service(EmbeddedStorageManager manager) {
    return new ApplicationService(new EclipseStoreApplicationRepository(manager),
        Clock.systemUTC());
  }

  private static void withStore(Path dir, Consumer<EmbeddedStorageManager> work) {
    EmbeddedStorageManager manager = EmbeddedStorage.start(dir.resolve("app-store"));
    try {
      work.accept(manager);
    } finally {
      manager.shutdown();
    }
  }
}
