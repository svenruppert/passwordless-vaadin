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
import com.skadisquad.my.security.model.AppUser;
import com.skadisquad.my.service.RegistrationError;
import com.skadisquad.my.service.RegistrationRequest;
import com.skadisquad.my.service.ApplicationServiceProvider;
import com.skadisquad.my.service.LoginNames;
import com.skadisquad.my.service.RegistrationService;
import com.skadisquad.my.views.ui.TrialBanner;
import com.skadisquad.my.views.ui.AuthShell;
import com.skadisquad.my.views.ui.LocaleSwitcher;
import com.skadisquad.my.views.ui.Sq;
import com.svenruppert.dependencies.core.logger.HasLogger;
import eu.jsentinel.jcustos.authorization.LoginSessionRotation;
import eu.jsentinel.jcustos.authorization.api.SubjectStores;
import com.vaadin.flow.component.Composite;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.VaadinRequest;
import com.vaadin.flow.component.textfield.Autocomplete;

import java.util.Optional;

/**
 * Self-service registration for applicants: name, e-mail, password twice
 * and the consent to the privacy notice. A successful registration signs
 * the new applicant in (with session rotation, as a password login does)
 * and opens {@link MyApplicationView}.
 */
@Route(RegisterView.NAV)
@PageTitle("SkadiSquad")
public class RegisterView extends Composite<Div>
    implements BeforeEnterObserver, HasLogger, I18nSupport {

  public static final String NAV = "register";

  public static final String ID_NAME = "register-name";
  public static final String ID_EMAIL = "register-email";
  public static final String ID_PASSWORD = "register-password";
  public static final String ID_PASSWORD_REPEAT = "register-password-repeat";
  public static final String ID_CONSENT = "register-consent";
  public static final String ID_SUBMIT = "register-submit";

  private static final String K_RUBRIC = "register.rubric";
  private static final String K_TITLE = "register.title";
  private static final String K_HINT = "register.hint";
  private static final String K_NAME = "register.field.name";
  private static final String K_EMAIL = "register.field.email";
  private static final String K_EMAIL_PH = "register.field.email.placeholder";
  private static final String K_PASSWORD = "register.field.password";
  private static final String K_PASSWORD_HELPER = "register.field.password.helper";
  private static final String K_PASSWORD_REPEAT = "register.field.passwordRepeat";
  private static final String K_CONSENT_1 = "register.consent.before";
  private static final String K_CONSENT_LINK = "register.consent.link";
  private static final String K_CONSENT_2 = "register.consent.after";
  private static final String K_SUBMIT = "register.action.submit";
  private static final String K_HAVE_ACCOUNT = "register.link.login";
  private static final String K_WELCOME = "register.success";

  private final TextField name = new TextField();
  private final EmailField email = new EmailField();
  private final PasswordField password = new PasswordField();
  private final PasswordField passwordRepeat = new PasswordField();
  private final Checkbox consent = new Checkbox();
  private final Button submit = new Button();

  public RegisterView() {
    name.setLabel(tr(K_NAME, "Name"));
    name.setId(ID_NAME);
    name.setAutocomplete(Autocomplete.NAME);
    name.setMaxLength(RegistrationService.MAX_NAME_LENGTH);
    name.setRequiredIndicatorVisible(true);

    email.setLabel(tr(K_EMAIL, "E-mail"));
    email.setId(ID_EMAIL);
    email.setPlaceholder(tr(K_EMAIL_PH, "you@example.com"));
    email.setAutocomplete(Autocomplete.EMAIL);
    email.setRequiredIndicatorVisible(true);

    password.setLabel(tr(K_PASSWORD, "Password"));
    password.setId(ID_PASSWORD);
    password.setHelperText(tr(K_PASSWORD_HELPER, "At least {0} characters.",
        RegistrationService.MIN_PASSWORD_LENGTH));
    password.setAutocomplete(Autocomplete.NEW_PASSWORD);
    password.setRequiredIndicatorVisible(true);
    password.setValueChangeMode(ValueChangeMode.ON_CHANGE);

    passwordRepeat.setLabel(tr(K_PASSWORD_REPEAT, "Repeat password"));
    passwordRepeat.setId(ID_PASSWORD_REPEAT);
    passwordRepeat.setAutocomplete(Autocomplete.NEW_PASSWORD);
    passwordRepeat.setRequiredIndicatorVisible(true);

    consent.setId(ID_CONSENT);
    Span consentLabel = new Span(
        new Span(tr(K_CONSENT_1, "I have read the") + " "),
        Sq.external(tr(K_CONSENT_LINK, "privacy notice"), Sq.PRIVACY_URL),
        new Span(tr(K_CONSENT_2, " and agree to be contacted by e-mail about my application.")));
    consent.setLabelComponent(consentLabel);

    submit.setText(tr(K_SUBMIT, "Create account"));
    submit.setId(ID_SUBMIT);
    submit.addClassName("sq-frame-button");
    submit.addClickListener(e -> register());
    submit.addClickShortcut(Key.ENTER);

    Div fields = new Div(name, email, password, passwordRepeat, consent, submit);
    fields.addClassName("sq-auth__fields");

    Div links = new Div(Sq.textLink(tr(K_HAVE_ACCOUNT, "I already have an account"),
        AppLoginView.class));
    links.addClassName("sq-auth__links");

    Div top = new Div(new LocaleSwitcher());
    top.addClassName("sq-auth__top");

    getContent().addClassName("sq-register");
    getContent().add(new AuthShell().withContent(
        top,
        Sq.rubric(tr(K_RUBRIC, "My area")),
        Sq.title(tr(K_TITLE, "Create account")),
        Sq.muted(tr(K_HINT,
            "One account per person. With it you write your application, submit it "
                + "and follow the decision.")),
        fields,
        links));
    TrialBanner.addTo(getContent());
  }

  @Override
  public void beforeEnter(BeforeEnterEvent event) {
    SubjectStores.subjectStore().currentSubject(AppUser.class)
        .ifPresent(user -> event.forwardTo(LandingTarget.forUser(user)));
  }

  private void register() {
    clearErrors();
    RegistrationRequest request = new RegistrationRequest(name.getValue(), email.getValue(),
        password.getValue(), passwordRepeat.getValue(), consent.getValue());
    RegistrationService.shared().register(request, clientAddress())
        .peek(this::signIn)
        .peekFailure(this::showError);
  }

  private void signIn(AppUser user) {
    SubjectStores.subjectStore().setCurrentSubject(user, AppUser.class);
    LoginSessionRotation.afterLogin();
    SessionBookkeeping.recordCurrentSession(user);
    // Now signed in as the new applicant: the draft starts with name and e-mail address.
    ApplicationServiceProvider.service()
        .openOrCreate(LoginNames.normalize(email.getValue().strip()));
    Notification note = Notification.show(tr(K_WELCOME, "Welcome, {0}.", user.name()),
        3000, Notification.Position.BOTTOM_CENTER);
    note.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    UI.getCurrent().navigate(MyApplicationView.class);
  }

  private void showError(RegistrationError error) {
    String message = message(error);
    switch (error) {
      case NAME_REQUIRED -> markInvalid(name, message);
      case EMAIL_INVALID, EMAIL_TAKEN -> markInvalid(email, message);
      case PASSWORD_TOO_SHORT, PASSWORD_COMPROMISED -> markInvalid(password, message);
      case PASSWORD_MISMATCH -> markInvalid(passwordRepeat, message);
      case CONSENT_REQUIRED -> {
        consent.setInvalid(true);
        consent.setErrorMessage(message);
      }
      default -> {
        // RATE_LIMITED concerns no single field
      }
    }
    Notification n = Notification.show(message, 5000, Notification.Position.BOTTOM_CENTER);
    n.addThemeVariants(NotificationVariant.LUMO_ERROR);
  }

  /** Translated text for a registration error. */
  String message(RegistrationError error) {
    return switch (error) {
      case NAME_REQUIRED -> tr("register.error.name", "Please enter your name.");
      case EMAIL_INVALID -> tr("register.error.email", "Please enter a valid e-mail address.");
      case PASSWORD_TOO_SHORT -> tr("register.error.passwordTooShort",
          "The password needs at least {0} characters.", RegistrationService.MIN_PASSWORD_LENGTH);
      case PASSWORD_MISMATCH -> tr("register.error.passwordMismatch",
          "The two passwords do not match.");
      case PASSWORD_COMPROMISED -> tr("register.error.passwordCompromised",
          "This password appears in lists of leaked passwords. Please choose another one.");
      case CONSENT_REQUIRED -> tr("register.error.consent",
          "Please confirm the privacy notice.");
      case EMAIL_TAKEN -> tr("register.error.emailTaken",
          "No new account can be created for this e-mail address. If you already have "
              + "one, please sign in.");
      case RATE_LIMITED -> tr("register.error.rateLimited",
          "Too many registrations from your connection. Please try again later.");
    };
  }

  private void clearErrors() {
    for (var field : new com.vaadin.flow.component.shared.HasValidationProperties[]{
        name, email, password, passwordRepeat, consent}) {
      field.setInvalid(false);
      field.setErrorMessage(null);
    }
  }

  private static void markInvalid(com.vaadin.flow.component.shared.HasValidationProperties field,
                                  String message) {
    field.setInvalid(true);
    field.setErrorMessage(message);
  }

  private static String clientAddress() {
    return Optional.ofNullable(VaadinRequest.getCurrent())
        .map(VaadinRequest::getRemoteAddr)
        .orElse(null);
  }
}
