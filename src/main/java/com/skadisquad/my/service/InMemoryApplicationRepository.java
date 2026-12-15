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

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Heap-only {@link ApplicationRepository}, for tests and as a fallback. */
public final class InMemoryApplicationRepository implements ApplicationRepository {

  private final Map<Long, Application> applications = new ConcurrentHashMap<>();

  @Override
  public Optional<Application> findByOwner(long ownerId) {
    return Optional.ofNullable(applications.get(ownerId));
  }

  @Override
  public List<Application> findAll() {
    return List.copyOf(applications.values());
  }

  @Override
  public void save(Application application) {
    applications.put(application.ownerId(), application);
  }

  @Override
  public boolean deleteByOwner(long ownerId) {
    return applications.remove(ownerId) != null;
  }
}
