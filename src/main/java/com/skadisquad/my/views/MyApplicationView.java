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

import com.skadisquad.my.domain.Application;
import com.skadisquad.my.domain.ApplicationSection;
import com.skadisquad.my.domain.ApplicationStatus;
import com.skadisquad.my.i18n.I18nSupport;
import com.skadisquad.my.security.model.AppUser;
import com.skadisquad.my.security.roles.VisibleFor;
import com.skadisquad.my.service.AccountService;
import com.skadisquad.my.service.ApplicationError;
import com.skadisquad.my.service.ApplicationService;
import com.skadisquad.my.service.ApplicationServiceProvider;
import com.skadisquad.my.views.application.ApplicationForm;
import com.skadisquad.my.views.application.ApplicationTexts;
import com.skadisquad.my.views.application.StatusSteps;
import com.skadisquad.my.views.ui.TrialBanner;
import com.skadisquad.my.views.ui.Sq;
import com.svenruppert.dependencies.core.logger.HasLogger;
import com.svenruppert.functional.result.Result;
import eu.jsentinel.jcustos.authorization.api.SubjectStores;
import eu.jsentinel.jcustos.logout.LogoutScope;
import eu.jsentinel.jcustos.logout.LogoutService;
import eu.jsentinel.jcustos.logout.SubjectId;
import eu.jsentinel.jcustos.logout.vaadin.DefaultVaadinLogoutGateway;
import eu.jsentinel.jcustos.logout.vaadin.VaadinLogoutService;
import com.vaadin.flow.component.Composite;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.html.Aside;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.router.BeforeLeaveEvent;
import com.vaadin.flow.router.BeforeLeaveObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import static com.skadisquad.my.security.roles.AuthorizationRole.APPLICANT;

/**
 * The applicant's own area (mockup "MyApplication"): status steps, the
 * application form (draft — every change is saved), submit and withdraw,
 * and the side panel "Deine Daten" with account deletion.
 */
@Route(value = MyApplicationView.NAV, layout = MainLayout.class)
@PageTitle("SkadiSquad")
@VisibleFor(APPLICANT)
public class MyApplicationView extends Composite<Div>
    implements BeforeLeaveObserver, HasLogger, I18nSupport {

  public static final String NAV = "my-application";

  public static final String ID_SAVE = "application-save";
  public static final String ID_SUBMIT = "application-submit";
  public static final String ID_WITHDRAW = "application-withdraw";
  public static final String ID_DELETE_ACCOUNT = "account-delete";
  public static final String ID_SAVED_AT = "application-saved-at";
  public static final String ID_STATUS_NOTE = "application-status-note";

  private static final LogoutService ACCOUNT_DELETED_LOGOUT =
      new VaadinLogoutService<>(
          SubjectStores.subjectStore(), AppUser.class,
          new DefaultVaadinLogoutGateway(),
          "/",
          /* closeVaadinSession= */ true,
          /* invalidateHttpSession= */ true);

  private final long userId;
  private final String userName;
  private final ApplicationForm form = new ApplicationForm();
  private final StatusSteps steps = new StatusSteps();
  private final Paragraph subline = Sq.subline("");
  private final Div statusNote = new Div();
  private final Div actions = new Div();
  private final Span savedAt = new Span();
  private Application application;
  private boolean dirty;

  public MyApplicationView() {
    AppUser user = currentUser();
    userId = user.id();
    userName = user.name();
    application = service().openOrCreate("").getOrThrow();

    statusNote.setId(ID_STATUS_NOTE);
    statusNote.addClassName("sq-status-note");
    savedAt.setId(ID_SAVED_AT);
    savedAt.addClassName("sq-frame__sub");
    actions.addClassName("sq-actions");

    Div mainColumn = new Div(form, actions);
    mainColumn.addClassName("sq-columns__main");
    Div columns = new Div(mainColumn, buildDataPanel());
    columns.addClassName("sq-columns");

    Div page = new Div(
        Sq.rubric(tr("myApplication.rubric", "Base camp week · Year I")),
        Sq.title(tr("myApplication.title", "My application")),
        subline, steps, statusNote, columns);
    page.addClassNames(Sq.CSS_WRAP, "sq-page");
    getContent().add(page);
    TrialBanner.addTo(getContent());

    form.setValue(application.content());
    form.addChangeListener(this::autosave);
    form.openFirstIncomplete();
    render();
  }

  @Override
  public void beforeLeave(BeforeLeaveEvent event) {
    if (dirty && application.status().editableByApplicant()) {
      saveDraft(false);
    }
  }

  // ── Rendering ──────────────────────────────────────────────────

  private void render() {
    ApplicationStatus status = application.status();
    steps.show(application);
    subline.setText(status.editableByApplicant()
        ? tr("myApplication.subline.draft", "Write at your own pace – your draft is kept.")
        : tr("myApplication.subline.submitted", "Your application is with the team."));
    form.setReadOnly(!status.editableByApplicant());
    renderStatusNote();
    renderActions();
  }

  private void renderStatusNote() {
    statusNote.removeAll();
    ApplicationStatus status = application.status();
    statusNote.setVisible(status != ApplicationStatus.DRAFT);
    String text = switch (status) {
      case DRAFT -> "";
      case SUBMITTED -> tr("myApplication.note.submitted",
          "Submitted on {0}. The team will read it soon. Until then you can withdraw it "
              + "to change something.", ApplicationTexts.date(application.submittedAt()));
      case IN_REVIEW -> tr("myApplication.note.inReview",
          "The team is reviewing your application.");
      case ACCEPTED -> tr("myApplication.note.accepted",
          "Accepted – we are looking forward to meeting you.");
      case REJECTED -> tr("myApplication.note.rejected",
          "Declined – thank you for your interest.");
    };
    statusNote.add(Sq.label(ApplicationTexts.status(status)), new Paragraph(text));
    if (status.decided() && !application.decisionNote().isBlank()) {
      Paragraph note = new Paragraph(application.decisionNote());
      note.addClassName("sq-status-note__message");
      statusNote.add(Sq.label(tr("myApplication.note.message", "Message from the team")), note);
    }
  }

  private void renderActions() {
    actions.removeAll();
    if (application.status().editableByApplicant()) {
      Button save = new Button();
      save.setId(ID_SAVE);
      save.addClassName("sq-frame-button");
      Span title = new Span(tr("myApplication.action.save", "Save draft"));
      title.addClassName("sq-frame__title");
      save.getElement().appendChild(title.getElement(), savedAt.getElement());
      save.addClickListener(e -> saveDraft(true));
      updateSavedAt();

      Button submit = new Button(tr("myApplication.action.submit", "Submit application"));
      submit.setId(ID_SUBMIT);
      submit.addClassName("sq-frame-button");
      submit.addClickListener(e -> submit());

      Span hint = new Span(tr("myApplication.action.hint",
          "You can submit as soon as the required answers and the consent are complete."));
      hint.addClassName(Sq.CSS_MUTED);
      actions.add(save, submit, hint);
    } else if (application.status().withdrawable()) {
      Button withdraw = new Button(tr("myApplication.action.withdraw", "Withdraw application"));
      withdraw.setId(ID_WITHDRAW);
      withdraw.addClassName("sq-frame-button");
      withdraw.addClickListener(e -> confirmWithdraw());
      Span hint = new Span(tr("myApplication.action.withdraw.hint",
          "Withdrawing turns it back into a draft that you can change and submit again."));
      hint.addClassName(Sq.CSS_MUTED);
      actions.add(withdraw, hint);
    }
  }

  private Aside buildDataPanel() {
    Button delete = new Button(tr("myApplication.data.delete", "Delete account and data"));
    delete.setId(ID_DELETE_ACCOUNT);
    delete.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
    delete.addClassName("sq-textlink");
    delete.addClickListener(e -> confirmDeleteAccount());

    Aside panel = new Aside(
        Sq.label(tr("myApplication.data.title", "Your data")),
        Sq.muted(tr("myApplication.data.signedInAs", "Signed in as {0}.", userName)),
        Sq.muted(tr("myApplication.data.body",
            "Health information is voluntary. You can delete your application and your "
                + "account at any time.")),
        delete);
    panel.addClassName("sq-panel");
    return panel;
  }

  private void updateSavedAt() {
    savedAt.setText(tr("myApplication.savedAt", "last saved: {0}",
        ApplicationTexts.dateTime(application.updatedAt())));
  }

  // ── Actions ────────────────────────────────────────────────────

  private void autosave() {
    dirty = true;
    saveDraft(false);
  }

  private void saveDraft(boolean explicit) {
    Result<Application, ApplicationError> result =
        service().saveDraft(form.getValue());
    result.peek(saved -> {
      application = saved;
      dirty = false;
      updateSavedAt();
      if (explicit) {
        success(tr("myApplication.saved", "Draft saved."));
      }
    }).peekFailure(this::showError);
  }

  private void submit() {
    service().submit(form.getValue())
        .peek(submitted -> {
          application = submitted;
          dirty = false;
          render();
          success(tr("myApplication.submitted", "Your application has been submitted."));
        })
        .peekFailure(error -> {
          if (error == ApplicationError.INCOMPLETE) {
            String missing = form.openFirstIncomplete()
                .map(ApplicationTexts::sectionTitle)
                .orElse("");
            warn(tr("myApplication.error.incomplete",
                "Not complete yet – please check the section \"{0}\".", missing));
          } else {
            showError(error);
          }
        });
  }

  private void confirmWithdraw() {
    ConfirmDialog dialog = new ConfirmDialog();
    dialog.setHeader(tr("myApplication.withdraw.header", "Withdraw application?"));
    dialog.setText(tr("myApplication.withdraw.text",
        "Your application becomes a draft again. The team no longer sees it until you "
            + "submit it again."));
    dialog.setCancelable(true);
    dialog.setCancelText(tr("common.cancel", "Cancel"));
    dialog.setConfirmText(tr("myApplication.withdraw.confirm", "Withdraw"));
    dialog.addConfirmListener(e -> withdraw());
    dialog.open();
  }

  void withdraw() {
    service().withdraw()
        .peek(withdrawn -> {
          application = withdrawn;
          render();
          success(tr("myApplication.withdrawn", "Your application is a draft again."));
        })
        .peekFailure(this::showError);
  }

  private void confirmDeleteAccount() {
    ConfirmDialog dialog = new ConfirmDialog();
    dialog.setHeader(tr("myApplication.deleteAccount.header", "Delete account and data?"));
    dialog.setText(tr("myApplication.deleteAccount.text",
        "Your application, your account and all your sessions are deleted for good. "
            + "This cannot be undone."));
    dialog.setCancelable(true);
    dialog.setCancelText(tr("common.cancel", "Cancel"));
    dialog.setConfirmText(tr("myApplication.deleteAccount.confirm", "Delete for good"));
    dialog.setConfirmButtonTheme("error primary");
    dialog.addConfirmListener(e -> deleteAccount());
    dialog.open();
  }

  void deleteAccount() {
    AccountService.standard().deleteAccount()
        .peek(removedSessions -> ACCOUNT_DELETED_LOGOUT.logout(
            SubjectId.of(String.valueOf(userId)), LogoutScope.CurrentSession))
        .peekFailure(this::showError);
  }

  private void showError(ApplicationError error) {
    warn(switch (error) {
      case NOT_FOUND -> tr("myApplication.error.notFound", "Your application was not found.");
      case NOT_EDITABLE -> tr("myApplication.error.notEditable",
          "Your application has been submitted and can no longer be changed.");
      case INCOMPLETE -> tr("myApplication.error.incompleteShort", "Not complete yet.");
      case INVALID_TRANSITION -> tr("myApplication.error.transition",
          "This step is not possible in the current status.");
      case FORBIDDEN -> tr("myApplication.error.forbidden",
          "You are not allowed to do this.");
    });
    service().findOwn().peek(current -> {
      application = current;
      form.setValue(current.content());
      render();
    });
  }

  private static ApplicationService service() {
    return ApplicationServiceProvider.service();
  }

  private static AppUser currentUser() {
    return SubjectStores.subjectStore().currentSubject(AppUser.class)
        .orElseThrow(() -> new IllegalStateException("MyApplicationView needs a signed-in applicant"));
  }

  /** The section the form would open next; for tests. */
  ApplicationSection firstIncompleteSection() {
    return form.openFirstIncomplete().orElse(null);
  }

  private static void success(String message) {
    Notification n = Notification.show(message, 3000, Notification.Position.BOTTOM_CENTER);
    n.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
  }

  private static void warn(String message) {
    Notification n = Notification.show(message, 5000, Notification.Position.BOTTOM_CENTER);
    n.addThemeVariants(NotificationVariant.LUMO_WARNING);
  }
}
