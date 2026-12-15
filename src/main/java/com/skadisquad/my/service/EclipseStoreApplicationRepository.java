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

import com.skadisquad.my.domain.Application;
import com.skadisquad.my.security.bootstrap.JCustosStorageProvider;
import com.skadisquad.my.security.storage.AppDataRoot;
import com.svenruppert.dependencies.core.logger.HasLogger;
import org.eclipse.store.storage.embedded.types.EmbeddedStorageManager;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Production {@link ApplicationRepository}: the applications live in
 * {@link AppDataRoot#applications} of the application-owned Eclipse-Store
 * manager — the same local store (under the configurable data directory)
 * that holds the user directory. Nothing leaves the data directory.
 *
 * <p>Every change stores the applications map, so additions, updates and
 * deletions are on disk when the call returns.
 */
public final class EclipseStoreApplicationRepository
    implements ApplicationRepository, HasLogger {

  private final EmbeddedStorageManager manager;
  private final AppDataRoot root;

  /** Production: the shared {@code app()} store of the jCustos storage pair. */
  public EclipseStoreApplicationRepository() {
    this(JCustosStorageProvider.app());
  }

  /** Binds to a caller-owned manager; its lifecycle stays with the caller. */
  public EclipseStoreApplicationRepository(EmbeddedStorageManager manager) {
    this.manager = Objects.requireNonNull(manager, "manager");
    this.root = AppDataRoot.bind(manager);
    logger().info("EclipseStoreApplicationRepository: {} applications in the app store",
        root.applications.size());
  }

  @Override
  public Optional<Application> findByOwner(long ownerId) {
    return Optional.ofNullable(root.applications.get(ownerId));
  }

  @Override
  public List<Application> findAll() {
    return List.copyOf(root.applications.values());
  }

  @Override
  public synchronized void save(Application application) {
    Objects.requireNonNull(application, "application");
    root.applications.put(application.ownerId(), application);
    manager.store(root.applications);
  }

  @Override
  public synchronized boolean deleteByOwner(long ownerId) {
    Application removed = root.applications.remove(ownerId);
    if (removed == null) {
      return false;
    }
    manager.store(root.applications);
    return true;
  }
}
