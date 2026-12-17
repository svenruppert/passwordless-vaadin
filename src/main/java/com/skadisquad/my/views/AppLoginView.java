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
import com.skadisquad.my.security.SessionBookkeeping;
import com.skadisquad.my.security.bootstrap.BootstrapWiring;
import com.skadisquad.my.security.model.AppUser;
import com.skadisquad.my.security.model.Credentials;
import com.skadisquad.my.security.model.UserDirectoryProvider;
import com.skadisquad.my.service.LoginNames;
import com.skadisquad.my.views.ui.AuthShell;
import com.skadisquad.my.views.ui.LocaleSwitcher;
import com.skadisquad.my.views.ui.Sq;
import com.svenruppert.dependencies.core.logger.HasLogger;
import eu.jsentinel.jcustos.authentication.AuthenticationService;
import eu.jsentinel.jcustos.authorization.LoginView;
import eu.jsentinel.jcustos.authorization.api.JCustosServiceResolver;
import eu.jsentinel.jcustos.authorization.api.SubjectStores;
import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.ComponentUtil;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.Shortcuts;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.textfield.Autocomplete;
import com.vaadin.flow.component.textfield.HasAutocomplete;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import java.util.Optional;
import java.util.stream.Stream;

import static com.skadisquad.my.views.AppLoginView.NAV;

/**
 * Login with e-mail address (or the administrator's user name) and
 * password (mockup "Login", password variant of part 1). The credential
 * check, brute-force throttling and session rotation are jCustos'
 * {@link LoginView}; this class only frames its card in the SkadiSquad
 * design and adds the links to registration and start page.
 */
@Route(NAV)
@PageTitle("SkadiSquad")
public class AppLoginView
    extends LoginView
    implements HasLogger, BeforeEnterObserver, I18nSupport {

  public static final String NAV = "login";

  private static final String K_CREDENTIALS_REJECTED = "login.error.credentialsRejected";
  private static final String K_RUBRIC = "login.rubric";
  private static final String K_TITLE = "login.title";
  private static final String K_HINT = "login.hint";
  private static final String K_REGISTER = "login.link.register";
  private static final String K_HOME = "login.link.home";

  private final AuthenticationService<Credentials, AppUser> authenticationService
      = JCustosServiceResolver.authenticationService();

  public AppLoginView() {
    HorizontalLayout wrapper = getContent();
    Component card = wrapper.getComponentAt(0);
    wrapper.removeAll();
    wrapper.setPadding(false);
    wrapper.setSpacing(false);
    wrapper.addClassName("sq-login");

    Div links = new Div(
        Sq.textLink(tr(K_REGISTER, "Create a new account"), RegisterView.class),
        Sq.textLink(tr(K_HOME, "Back to the start page"), PublicHomeView.class));
    links.addClassName("sq-auth__links");

    Div top = new Div(new LocaleSwitcher());
    top.addClassName("sq-auth__top");

    AuthShell shell = new AuthShell().withContent(
        top,
        Sq.rubric(tr(K_RUBRIC, "My area")),
        Sq.title(tr(K_TITLE, "Sign in")),
        Sq.muted(tr(K_HINT, "With your e-mail address and your password.")),
        card,
        links);
    wrapper.add(shell);
    wrapper.expand(shell);

    // Let password managers recognize the jCustos fields as a sign-in form.
    applyAutocomplete(TF_USERNAME_ID, Autocomplete.USERNAME);
    applyAutocomplete(PF_PASSWORD_ID, Autocomplete.CURRENT_PASSWORD);

    // jCustos's LoginView doesn't bind Enter to the login button.
    Shortcuts.addShortcutListener(this,
        this::clickLoginButton, Key.ENTER).listenOn(this);
  }

  private void applyAutocomplete(String fieldId, Autocomplete autocomplete) {
    walk(this)
        .filter(HasAutocomplete.class::isInstance)
        .filter(c -> c.getId().map(fieldId::equals).orElse(false))
        .map(HasAutocomplete.class::cast)
        .forEach(field -> field.setAutocomplete(autocomplete));
  }

  private void clickLoginButton() {
    findLoginButton().ifPresent(btn ->
        ComponentUtil.fireEvent(btn, new ClickEvent<>(btn,
            /*fromClient=*/false,
            0, 0, 0, 0, 0, 0,
            false, false, false, false)));
  }

  private Optional<Button> findLoginButton() {
    return walk(this)
        .filter(Button.class::isInstance)
        .map(Button.class::cast)
        .filter(b -> b.getId().map(BTN_LOGIN_ID::equals).orElse(false))
        .findFirst();
  }

  private static Stream<Component> walk(Component root) {
    return Stream.concat(Stream.of(root), root.getChildren().flatMap(AppLoginView::walk));
  }

  @Override
  public void beforeEnter(BeforeEnterEvent event) {
    if (BootstrapWiring.instance().stateService().bootstrapRequired()) {
      event.forwardTo(SetupView.class);
    }
  }

  @Override
  public boolean checkCredentials() {
    Credentials credentials = new Credentials(LoginNames.normalize(username()), password());
    boolean ok = authenticationService.checkCredentials(credentials);
    if (ok) {
      UserDirectoryProvider.directory().findByCredentials(credentials).ifPresent(user ->
          SubjectStores.subjectStore().setCurrentSubject(user, AppUser.class));
    }
    return ok;
  }

  /**
   * Records the session after the login rotated its id. Recorded inside
   * {@link #checkCredentials()}, the record carried the id from before the rotation: the
   * session list showed a dead session as active, and neither sign-out nor an administrator's
   * revocation reached the live session.
   */
  @Override
  protected void onSessionRotated(String previousSessionId, String currentSessionId) {
    SubjectStores.subjectStore().currentSubject(AppUser.class)
        .ifPresent(SessionBookkeeping::recordCurrentSession);
  }

  @Override
  public void reactOnFailedLogin() {
    logger().info("Login rejected — invalid credentials");
    Notification.show(tr(K_CREDENTIALS_REJECTED, "Credentials not accepted."));
  }

  @Override
  public void navigateToApp() {
    UI.getCurrent().navigate(LandingTarget.forUser(
        SubjectStores.subjectStore().currentSubject(AppUser.class).orElse(null)));
  }
}
