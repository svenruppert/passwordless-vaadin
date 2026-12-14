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

package com.skadisquad.my.security;

import com.skadisquad.my.security.model.AppUser;
import com.skadisquad.my.views.AppLoginView;
import com.skadisquad.my.views.PublicHomeView;
import eu.jsentinel.jcustos.authorization.LoginListener;
import eu.jsentinel.jcustos.authorization.LoginView;
import com.vaadin.flow.component.Component;

/**
 * Wires the framework's authentication-phase navigation listener to
 * the application's login and default route classes. Registered via
 * {@code META-INF/services/eu.jsentinel.jcustos.authorization.LoginListener}.
 */
public class AppLoginListener extends LoginListener<AppUser> {

  @Override
  public void notARestrictedTarget(Class<?> navigationTarget) {
    logger().info("Unrestricted navigation target — no login required: {}",
        navigationTarget.getSimpleName());
  }

  @Override
  public Class<? extends LoginView> loginNavigationTarget() {
    return AppLoginView.class;
  }

  /**
   * Role-neutral fallback target. The role-specific landing view is
   * chosen after a successful login in {@code AppLoginView#navigateToApp()}
   * via {@code LandingTarget}.
   */
  @Override
  public Class<? extends Component> defaultNavigationTarget() {
    return PublicHomeView.class;
  }
}
