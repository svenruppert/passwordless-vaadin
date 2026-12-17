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
import com.skadisquad.my.views.MyApplicationView;
import com.skadisquad.my.views.PublicHomeView;
import com.skadisquad.my.views.RegisterView;
import com.skadisquad.my.views.ui.TrialBanner;
import com.vaadin.browserless.BrowserlessTest;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import eu.jsentinel.jcustos.authorization.api.SubjectStores;
import junit.com.skadisquad.my.TestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("TrialBanner — trial-operation notice on start page, registration, applicant area")
class TrialBannerBrowserlessTest extends BrowserlessTest {

  @BeforeEach
  void setUp() {
    TestSupport.seedAdminAndResetBootstrap();
    TestSupport.freshApplications();
    SubjectStores.subjectStore().deleteCurrentSubject(AppUser.class);
  }

  @Test
  @DisplayName("the start page shows the notice with the link to the website's form")
  void startPage() {
    navigate(PublicHomeView.class);
    assertBannerShown();
  }

  @Test
  @DisplayName("the registration shows the notice")
  void registration() {
    navigate(RegisterView.class);
    assertBannerShown();
  }

  @Test
  @DisplayName("the applicant area shows the notice")
  void applicantArea() {
    SubjectStores.subjectStore().setCurrentSubject(
        TestSupport.applicant(41L, "Finn"), AppUser.class);
    navigate(MyApplicationView.class);
    assertBannerShown();
  }

  @Test
  @DisplayName("only an explicit 'false' switches the notice off")
  void switchLogic() {
    assertTrue(TrialBanner.enabledBy(null));
    assertTrue(TrialBanner.enabledBy(""));
    assertTrue(TrialBanner.enabledBy("true"));
    assertFalse(TrialBanner.enabledBy("false"));
    assertFalse(TrialBanner.enabledBy(" FALSE "));
  }

  private void assertBannerShown() {
    Div banner = findInView(Div.class).id(TrialBanner.ID);
    String text = banner.getElement().getTextRecursively();
    assertTrue(text.contains("Trial operation – please do not send real applications."), text);
    Anchor link = find(Anchor.class, banner).single();
    assertEquals(TrialBanner.APPLY_URL, link.getHref());
    assertEquals("https://skadisquad.com/anfrage/", link.getHref());
    Component first = banner.getParent().orElseThrow().getChildren().findFirst().orElseThrow();
    assertEquals(banner, first, "the notice sits above the page content");
  }
}
