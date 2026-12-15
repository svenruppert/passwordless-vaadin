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
import java.util.Optional;

/** Storage of applications, keyed by the owner's account id. */
public interface ApplicationRepository {

  Optional<Application> findByOwner(long ownerId);

  List<Application> findAll();

  /** Inserts or replaces the application of {@link Application#ownerId()}. */
  void save(Application application);

  /** Removes the application; {@code true} when there was one. */
  boolean deleteByOwner(long ownerId);
}
