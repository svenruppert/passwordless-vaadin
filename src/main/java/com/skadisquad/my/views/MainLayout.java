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
import com.skadisquad.my.security.permissions.AppPermission;
import com.skadisquad.my.security.roles.AuthorizationRole;
import com.skadisquad.my.views.ui.LocaleSwitcher;
import com.skadisquad.my.views.ui.Sq;
import com.svenruppert.dependencies.core.logger.HasLogger;
import eu.jsentinel.jcustos.authorization.api.AuthorizationService;
import eu.jsentinel.jcustos.authorization.api.JCustosServiceResolver;
import eu.jsentinel.jcustos.authorization.api.SubjectStores;
import eu.jsentinel.jcustos.logout.LogoutScope;
import eu.jsentinel.jcustos.logout.LogoutService;
import eu.jsentinel.jcustos.logout.SubjectId;
import eu.jsentinel.jcustos.logout.vaadin.DefaultVaadinLogoutGateway;
import eu.jsentinel.jcustos.logout.vaadin.VaadinLogoutService;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasElement;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Footer;
import com.vaadin.flow.component.html.Header;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.html.Nav;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.RouterLayout;
import com.vaadin.flow.router.RouterLink;

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Page frame of all views except login, registration and setup: header
 * with logo, "SKADISQUAD" and the navigation, the routed content, and the
 * footer with the website's privacy notice and imprint.
 *
 * <p>The navigation follows the signed-in subject's permissions: anonymous
 * visitors get "Zur Website" and "Anmelden", applicants "Meine Bewerbung",
 * the team "Bewerbungen", administrators the administration views. The
 * header wraps onto several lines on narrow screens.
 */
public class MainLayout extends Div
    implements RouterLayout, HasLogger, BeforeEnterObserver, I18nSupport {

  public static final String CSS_NAV = "sq-nav";
  public static final String CSS_NAV_LINK = "sq-nav__link";

  private static final String K_BRAND_SUB = "layout.brand.sub";
  private static final String K_BRAND_SUB_TEAM = "layout.brand.subTeam";
  private static final String K_LOGO_ALT = "layout.logo.alt";
  private static final String K_NAV_WEBSITE = "nav.website";
  private static final String K_NAV_MY_APPLICATION = "nav.myApplication";
  private static final String K_NAV_TEAM = "nav.team";
  private static final String K_NAV_AUDIT = "nav.audit";
  private static final String K_NAV_SESSIONS = "nav.sessions";
  private static final String K_NAV_ROLES = "nav.roles";
  private static final String K_SIGN_IN = "common.signIn";
  private static final String K_SIGN_OUT = "common.signOut";
  private static final String K_FOOTER_CLAIM = "layout.footer.claim";
  private static final String K_FOOTER_PRIVACY = "layout.footer.privacy";
  private static final String K_FOOTER_IMPRINT = "layout.footer.imprint";

  private static final LogoutService LOGOUT_SERVICE =
      new VaadinLogoutService<>(
          SubjectStores.subjectStore(), AppUser.class,
          new DefaultVaadinLogoutGateway(),
          "/" + AppLoginView.NAV,
          /* closeVaadinSession= */ true,
          /* invalidateHttpSession= */ true);

  private final Div brandSlot = new Div();
  private final Nav nav = new Nav();
  private final Main main = new Main();

  public MainLayout() {
    addClassName("sq-app");

    Header header = new Header();
    header.addClassName("sq-header");
    Div headerInner = new Div(brandSlot, nav);
    headerInner.addClassNames(Sq.CSS_WRAP, "sq-header__inner");
    header.add(headerInner);
    nav.addClassName(CSS_NAV);

    main.addClassName("sq-main");

    add(header, main, buildFooter());
    rebuild();
  }

  @Override
  public void beforeEnter(BeforeEnterEvent event) {
    rebuild();
  }

  @Override
  public void showRouterLayoutContent(HasElement content) {
    main.getElement().removeAllChildren();
    if (content != null) {
      main.getElement().appendChild(Objects.requireNonNull(content.getElement()));
    }
  }

  // ── Header ─────────────────────────────────────────────────────

  private void rebuild() {
    Optional<AppUser> subject = currentSubject();
    Set<String> grants = subject.map(MainLayout::permissionsOf).orElseGet(Set::of);

    brandSlot.removeAll();
    brandSlot.add(buildBrand(subject));

    nav.removeAll();
    if (subject.isEmpty()) {
      nav.add(navAnchor(tr(K_NAV_WEBSITE, "To the website"), Sq.WEBSITE_URL));
    }
    if (grants.contains(AppPermission.APPLICATION_OWN.permissionName().value())) {
      nav.add(navLink(tr(K_NAV_MY_APPLICATION, "My application"), MyApplicationView.class));
    }
    if (grants.contains(AppPermission.TEAM_VIEW.permissionName().value())) {
      nav.add(navLink(tr(K_NAV_TEAM, "Applications"), TeamView.class));
    }
    if (grants.contains(AppPermission.AUDIT_READ.permissionName().value())) {
      nav.add(navLink(tr(K_NAV_AUDIT, "Audit log"), AuditView.class));
    }
    if (grants.contains(AppPermission.ADMIN_SESSIONS.permissionName().value())) {
      nav.add(navLink(tr(K_NAV_SESSIONS, "Sessions"), SessionsView.class));
    }
    if (grants.contains(AppPermission.ADMIN_ROLES.permissionName().value())) {
      nav.add(navLink(tr(K_NAV_ROLES, "Roles"), AdminRolesView.class));
    }
    nav.add(new LocaleSwitcher());
    nav.add(subject.isPresent() ? signOutButton() : signInLink());
  }

  private Component buildBrand(Optional<AppUser> subject) {
    boolean team = subject.map(user -> user.roles().contains(AuthorizationRole.TEAM))
        .orElse(false);
    RouterLink brand = new RouterLink(PublicHomeView.class);
    brand.addClassName("sq-brand");
    Span name = new Span("SKADISQUAD");
    name.addClassName("sq-brand__name");
    Span sub = new Span(team
        ? tr(K_BRAND_SUB_TEAM, "Team")
        : tr(K_BRAND_SUB, "My area"));
    sub.addClassName("sq-brand__sub");
    Div text = new Div(name, sub);
    text.addClassName("sq-brand__text");
    brand.add(Sq.logo(tr(K_LOGO_ALT, "SkadiSquad logo")), text);
    return brand;
  }

  private static RouterLink navLink(String text, Class<? extends Component> target) {
    RouterLink link = new RouterLink(text, target);
    link.addClassName(CSS_NAV_LINK);
    return link;
  }

  private static Component navAnchor(String text, String url) {
    Component anchor = Sq.external(text, url);
    anchor.addClassName(CSS_NAV_LINK);
    return anchor;
  }

  private RouterLink signInLink() {
    RouterLink signIn = new RouterLink(tr(K_SIGN_IN, "Sign in"), AppLoginView.class);
    signIn.addClassNames("sq-frame", "sq-frame--small");
    return signIn;
  }

  private Button signOutButton() {
    Button signOut = new Button(tr(K_SIGN_OUT, "Sign out"), e -> logout());
    signOut.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
    signOut.addClassName(CSS_NAV_LINK);
    return signOut;
  }

  // ── Footer ─────────────────────────────────────────────────────

  private Footer buildFooter() {
    Footer footer = new Footer();
    footer.addClassName("sq-footer");
    Span claim = new Span(tr(K_FOOTER_CLAIM, "SkadiSquad · Arctic winter training"));
    Div links = new Div(
        Sq.external(tr(K_FOOTER_PRIVACY, "Privacy"), Sq.PRIVACY_URL),
        Sq.external(tr(K_FOOTER_IMPRINT, "Imprint"), Sq.IMPRINT_URL));
    links.addClassName("sq-footer__links");
    Div inner = new Div(claim, links);
    inner.addClassNames(Sq.CSS_WRAP, "sq-footer__inner");
    footer.add(inner);
    return footer;
  }

  // ── Subject ────────────────────────────────────────────────────

  private static Optional<AppUser> currentSubject() {
    return SubjectStores.subjectStore().currentSubject(AppUser.class);
  }

  private static Set<String> permissionsOf(AppUser subject) {
    AuthorizationService<AppUser> authz = JCustosServiceResolver.authorizationService();
    Set<String> names = new LinkedHashSet<>();
    authz.permissionsFor(subject).permissionNames()
        .forEach(name -> names.add(name.value()));
    return names;
  }

  /** Signs the current subject out of this browser session and returns to the login. */
  static void logout() {
    SubjectId subjectId = currentSubject()
        .map(u -> SubjectId.of(String.valueOf(u.id())))
        .orElse(SubjectId.of("anonymous"));
    LOGOUT_SERVICE.logout(subjectId, LogoutScope.CurrentSession);
  }
}
