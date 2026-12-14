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

package junit.com.skadisquad.my.views;

import com.skadisquad.my.security.model.AppUser;
import com.skadisquad.my.security.roles.AuthorizationRole;
import com.skadisquad.my.views.AdminRolesView;
import com.skadisquad.my.views.LandingTarget;
import com.skadisquad.my.views.MyApplicationView;
import com.skadisquad.my.views.PublicHomeView;
import com.skadisquad.my.views.TeamView;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.assertSame;

@DisplayName("LandingTarget — post-login view per role")
class LandingTargetTest {

  private static AppUser user(AuthorizationRole first, AuthorizationRole... rest) {
    return new AppUser(1L, "u", EnumSet.of(first, rest));
  }

  @Test
  @DisplayName("no subject → public start page")
  void nullSubjectGoesHome() {
    assertSame(PublicHomeView.class, LandingTarget.forUser(null));
  }

  @Test
  @DisplayName("roleless subject → public start page")
  void rolelessGoesHome() {
    assertSame(PublicHomeView.class, LandingTarget.forUser(
        new AppUser(2L, "n", EnumSet.noneOf(AuthorizationRole.class))));
  }

  @Test
  @DisplayName("applicant → MyApplicationView")
  void applicantLandsOnOwnApplication() {
    assertSame(MyApplicationView.class,
        LandingTarget.forUser(user(AuthorizationRole.APPLICANT)));
  }

  @Test
  @DisplayName("team member → TeamView, also when combined with ADMIN")
  void teamLandsOnTeamView() {
    assertSame(TeamView.class, LandingTarget.forUser(user(AuthorizationRole.TEAM)));
    assertSame(TeamView.class,
        LandingTarget.forUser(user(AuthorizationRole.ADMIN, AuthorizationRole.TEAM)));
  }

  @Test
  @DisplayName("TEAM wins over APPLICANT")
  void teamWinsOverApplicant() {
    assertSame(TeamView.class,
        LandingTarget.forUser(user(AuthorizationRole.APPLICANT, AuthorizationRole.TEAM)));
  }

  @Test
  @DisplayName("ADMIN only → role administration")
  void adminOnlyLandsOnRoleAdmin() {
    assertSame(AdminRolesView.class, LandingTarget.forUser(user(AuthorizationRole.ADMIN)));
  }
}
