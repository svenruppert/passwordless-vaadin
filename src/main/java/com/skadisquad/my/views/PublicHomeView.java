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

import com.skadisquad.my.i18n.I18nSupport;
import com.skadisquad.my.security.model.AppUser;
import com.skadisquad.my.security.roles.AuthorizationRole;
import com.skadisquad.my.views.ui.TrialBanner;
import com.skadisquad.my.views.ui.Sq;
import eu.jsentinel.jcustos.authorization.api.SubjectStores;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Composite;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Section;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;

import java.util.Optional;

/**
 * Public start page (mockup "Main"): hero with the aurora photo, the call
 * to action "Bewerbung beginnen", the four-step strip and the three-step
 * explanation.
 */
@Route(value = PublicHomeView.NAV, layout = MainLayout.class)
public class PublicHomeView extends Composite<Div>
    implements BeforeEnterObserver, I18nSupport {

  public static final String NAV = "";

  private static final String K_RUBRIC = "home.rubric";
  private static final String K_TITLE_1 = "home.title.line1";
  private static final String K_TITLE_2 = "home.title.line2";
  private static final String K_SUBLINE = "home.subline";
  private static final String K_LEAD = "home.lead";
  private static final String K_CTA = "home.cta.start";
  private static final String K_CTA_SUB = "home.cta.start.sub";
  private static final String K_CTA_OWN = "home.cta.own";
  private static final String K_CTA_TEAM = "home.cta.team";
  private static final String K_HAVE_ACCOUNT = "home.link.haveAccount";
  private static final String K_STRIP_1 = "home.strip.account";
  private static final String K_STRIP_2 = "home.strip.write";
  private static final String K_STRIP_3 = "home.strip.submit";
  private static final String K_STRIP_4 = "home.strip.follow";
  private static final String K_STEP_1_TITLE = "home.step.account.title";
  private static final String K_STEP_1_BODY = "home.step.account.body";
  private static final String K_STEP_2_TITLE = "home.step.application.title";
  private static final String K_STEP_2_BODY = "home.step.application.body";
  private static final String K_STEP_3_TITLE = "home.step.decision.title";
  private static final String K_STEP_3_BODY = "home.step.decision.body";

  private final Div actions = new Div();

  public PublicHomeView() {
    Div root = getContent();
    root.addClassName("sq-home");
    root.add(buildHero(), buildStrip(), buildSteps());
    TrialBanner.addTo(root);
  }

  private Section buildHero() {
    H1 title = new H1(new Span(tr(K_TITLE_1, "Your way")), new Span(tr(K_TITLE_2, "to base camp")));
    title.addClassName("sq-display");

    Div text = new Div(
        Sq.rubric(tr(K_RUBRIC, "SkadiSquad · Application")),
        title,
        Sq.subline(tr(K_SUBLINE, "Write it in peace. Send it when you are ready.")),
        Sq.lead(tr(K_LEAD,
            "Create an account, write your application at your own pace and follow "
                + "how it moves on. Your data stays with us — and you can delete it yourself "
                + "at any time.")));
    text.addClassName("sq-hero__text");

    actions.addClassName("sq-hero__actions");
    renderActions();

    Div inner = new Div(text, actions);
    inner.addClassNames(Sq.CSS_WRAP, "sq-hero__inner");
    Section hero = new Section(inner);
    hero.addClassName("sq-hero");
    return hero;
  }

  /** The calls to action depend on the subject; Vaadin may reuse this view instance. */
  @Override
  public void beforeEnter(BeforeEnterEvent event) {
    renderActions();
  }

  private void renderActions() {
    actions.removeAll();
    Optional<AppUser> subject = SubjectStores.subjectStore().currentSubject(AppUser.class);
    if (subject.isPresent()) {
      boolean team = subject.get().roles().contains(AuthorizationRole.TEAM);
      actions.add(Sq.frameLink(
          team ? tr(K_CTA_TEAM, "To the applications") : tr(K_CTA_OWN, "To my application"),
          null, LandingTarget.forUser(subject.get())));
    } else {
      actions.add(
          Sq.frameLink(tr(K_CTA, "Start your application"),
              tr(K_CTA_SUB, "Base camp week in Lapland · up to seven people"),
              RegisterView.class),
          Sq.textLink(tr(K_HAVE_ACCOUNT, "I already have an account →"), AppLoginView.class));
    }
  }

  private Section buildStrip() {
    Div inner = new Div();
    inner.addClassNames(Sq.CSS_WRAP, "sq-strip__inner");
    String[] labels = {
        tr(K_STRIP_1, "Create account"),
        tr(K_STRIP_2, "Write application"),
        tr(K_STRIP_3, "Submit"),
        tr(K_STRIP_4, "Follow the decision")};
    for (int i = 0; i < labels.length; i++) {
      if (i > 0) {
        Span dot = new Span("·");
        dot.addClassName("sq-strip__dot");
        inner.add(dot);
      }
      inner.add(new Span(labels[i]));
    }
    Section strip = new Section(inner);
    strip.addClassName("sq-strip");
    return strip;
  }

  private Section buildSteps() {
    Section steps = new Section(
        step(tr(K_STEP_1_TITLE, "I · Account"), tr(K_STEP_1_BODY,
            "You sign up with your e-mail address and a password. Only you and the "
                + "team see your application.")),
        step(tr(K_STEP_2_TITLE, "II · Application"), tr(K_STEP_2_BODY,
            "Experience, fitness, motivation — save, keep writing later, submit when "
                + "you are ready.")),
        step(tr(K_STEP_3_TITLE, "III · Decision"), tr(K_STEP_3_BODY,
            "You can see at any time where your application stands. You can delete "
                + "your data yourself.")));
    steps.addClassNames(Sq.CSS_WRAP, "sq-steps");
    return steps;
  }

  private static Component step(String title, String body) {
    Div step = new Div(Sq.label(title), new Paragraph(body));
    step.addClassName("sq-step");
    return step;
  }
}
