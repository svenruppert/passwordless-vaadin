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

package com.skadisquad.my.views;

import com.skadisquad.my.security.model.AppUser;
import com.skadisquad.my.security.roles.AuthorizationRole;
import com.vaadin.flow.component.Component;

/**
 * Picks the post-login landing view for a subject: team members
 * (and admins, who also hold {@code TEAM}) land on {@link TeamView},
 * applicants on {@link MyApplicationView}, everyone else on the
 * public start page.
 */
public final class LandingTarget {

  private LandingTarget() {
  }

  public static Class<? extends Component> forUser(AppUser user) {
    if (user == null) {
      return PublicHomeView.class;
    }
    if (user.roles().contains(AuthorizationRole.TEAM)) {
      return TeamView.class;
    }
    if (user.roles().contains(AuthorizationRole.APPLICANT)) {
      return MyApplicationView.class;
    }
    if (user.roles().contains(AuthorizationRole.ADMIN)) {
      return AdminRolesView.class;
    }
    return PublicHomeView.class;
  }
}
