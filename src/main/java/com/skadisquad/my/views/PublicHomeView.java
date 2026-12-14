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
import com.skadisquad.my.views.ui.FeatureCard;
import com.skadisquad.my.views.ui.TemplateBrand;
import eu.jsentinel.jcustos.authorization.api.SubjectStores;
import com.vaadin.flow.component.Composite;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;

/**
 * Public start page of my.skadisquad.com.
 *
 * <p>Hero with eyebrow + headline + lede + call to action, followed
 * by a three-card grid that explains how applying works.
 *
 * <p>Strings + icons come from {@link TemplateBrand} — rebrand the
 * fork by editing that single class.
 */
@Route(value = PublicHomeView.NAV, layout = MainLayout.class)
public class PublicHomeView extends Composite<VerticalLayout>
    implements I18nSupport {

  public static final String NAV = "";

  // i18n keys
  private static final String K_EYEBROW = "home.hero.eyebrow";
  private static final String K_CTA_MY_AREA = "home.hero.cta.openMyArea";
  private static final String K_CTA_SIGNIN = "home.hero.cta.signIn";
  private static final String K_FEAT_APPLY_TITLE = "home.feature.apply.title";
  private static final String K_FEAT_APPLY_BODY = "home.feature.apply.body";
  private static final String K_FEAT_REVIEW_TITLE = "home.feature.review.title";
  private static final String K_FEAT_REVIEW_BODY = "home.feature.review.body";
  private static final String K_FEAT_SIGNIN_TITLE = "home.feature.signin.title";
  private static final String K_FEAT_SIGNIN_BODY = "home.feature.signin.body";

  public PublicHomeView() {
    VerticalLayout content = getContent();
    content.setSpacing(false);
    content.setPadding(false);
    content.getStyle().set("gap", "var(--lumo-space-xl)");
    content.setAlignItems(FlexComponent.Alignment.STRETCH);

    content.add(buildHero());
    content.add(buildFeatureGrid());
  }

  // ── Hero ───────────────────────────────────────────────────────

  private Div buildHero() {
    Div hero = new Div();
    hero.addClassName(TemplateBrand.CSS_HERO_SURFACE);

    Span eyebrow = new Span(VaadinIcon.FLASH.create(),
        new Span(tr(K_EYEBROW, "Arctic winter training")));
    eyebrow.addClassName("app-hero-eyebrow");

    H1 title = new H1(TemplateBrand.NAME);
    title.addClassName("app-hero-title");

    Paragraph lede = new Paragraph(TemplateBrand.LANDING_INTRO);
    lede.addClassName("app-hero-lede");

    HorizontalLayout ctaRow = new HorizontalLayout();
    ctaRow.setSpacing(true);
    ctaRow.setAlignItems(FlexComponent.Alignment.CENTER);
    ctaRow.getStyle().set("margin-top", "var(--lumo-space-l)");
    ctaRow.add(buildPrimaryCta());

    Div inner = new Div(eyebrow, title, lede, ctaRow);
    inner.getStyle().set("display", "flex");
    inner.getStyle().set("flex-direction", "column");
    inner.getStyle().set("align-items", "flex-start");
    inner.getStyle().set("position", "relative");
    inner.getStyle().set("z-index", "1");
    hero.add(inner);
    return hero;
  }

  private Button buildPrimaryCta() {
    var subject = SubjectStores.subjectStore().currentSubject(AppUser.class);
    if (subject.isPresent()) {
      Button toMyArea = new Button(tr(K_CTA_MY_AREA, "Open my area"),
          VaadinIcon.ARROW_RIGHT.create(),
          e -> UI.getCurrent().navigate(LandingTarget.forUser(subject.get())));
      toMyArea.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_LARGE);
      toMyArea.setIconAfterText(true);
      return toMyArea;
    }
    Button signIn = new Button(tr(K_CTA_SIGNIN, "Sign in"),
        VaadinIcon.ARROW_RIGHT.create(),
        e -> UI.getCurrent().navigate(AppLoginView.class));
    signIn.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_LARGE);
    signIn.setIconAfterText(true);
    return signIn;
  }

  // ── Feature grid ───────────────────────────────────────────────

  private FlexLayout buildFeatureGrid() {
    FlexLayout grid = new FlexLayout(
        new FeatureCard(VaadinIcon.FILE_TEXT_O,
            tr(K_FEAT_APPLY_TITLE, "Apply"),
            tr(K_FEAT_APPLY_BODY,
                "Tell us who you are and why you want to join the "
                    + "SkadiSquad winter training.")),
        new FeatureCard(VaadinIcon.GROUP,
            tr(K_FEAT_REVIEW_TITLE, "Team review"),
            tr(K_FEAT_REVIEW_BODY,
                "The SkadiSquad team reviews every application and "
                    + "gets back to you.")),
        new FeatureCard(VaadinIcon.KEY,
            tr(K_FEAT_SIGNIN_TITLE, "Secure sign-in"),
            tr(K_FEAT_SIGNIN_BODY,
                "Your application stays behind your personal account.")));
    grid.setFlexWrap(FlexLayout.FlexWrap.WRAP);
    grid.getStyle().set("gap", "var(--lumo-space-l)");
    grid.getStyle().set("padding", "0 var(--lumo-space-s)");
    return grid;
  }
}
