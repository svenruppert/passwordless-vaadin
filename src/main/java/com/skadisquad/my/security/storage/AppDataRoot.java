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

package com.skadisquad.my.security.storage;

import com.skadisquad.my.domain.Application;
import com.skadisquad.my.security.model.EclipseStoreUserDirectoryPersistence.AppUsersRoot;
import com.skadisquad.my.security.model.StoredUser;
import com.svenruppert.dependencies.core.logger.HasLogger;
import org.eclipse.store.storage.embedded.types.EmbeddedStorageManager;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Root object of the application-owned Eclipse-Store manager (the
 * {@code app()} half of the jCustos storage pair under
 * {@link AppStoragePaths#baseDir()}). It holds everything the application
 * persists itself:
 *
 * <ul>
 *   <li>{@link #users} — the user directory (login name → stored user)</li>
 *   <li>{@link #applications} — the applications, keyed by the owner's account id</li>
 * </ul>
 *
 * <p>Writers store the map they changed ({@code manager.store(root.applications)}),
 * which persists additions, replacements and removals alike.
 */
public final class AppDataRoot {

  public final Map<String, StoredUser> users = new ConcurrentHashMap<>();
  public final Map<Long, Application> applications = new ConcurrentHashMap<>();

  /**
   * Returns the root of the given manager, creating it on a fresh store. A
   * store written by the template (root type
   * {@link AppUsersRoot}) is migrated in place: the users move over,
   * the new root replaces the old one.
   */
  public static AppDataRoot bind(EmbeddedStorageManager manager) {
    Objects.requireNonNull(manager, "manager");
    synchronized (manager) {
      Object loaded = manager.root();
      if (loaded instanceof AppDataRoot existing) {
        return existing;
      }
      AppDataRoot fresh = new AppDataRoot();
      if (loaded instanceof AppUsersRoot legacy) {
        fresh.users.putAll(legacy.users);
        HasLogger.staticLogger().info(
            "AppDataRoot: migrated {} users from the template's user root", legacy.users.size());
      } else if (loaded != null) {
        throw new IllegalStateException(
            "Unexpected app-store root type: " + loaded.getClass().getName()
                + " — expected " + AppDataRoot.class.getName());
      }
      manager.setRoot(fresh);
      manager.storeRoot();
      return fresh;
    }
  }
}
