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
import com.skadisquad.my.domain.ApplicationStatus;
import com.skadisquad.my.i18n.I18nSupport;
import com.skadisquad.my.security.roles.VisibleFor;
import com.skadisquad.my.service.ApplicationError;
import com.skadisquad.my.service.ApplicationService;
import com.skadisquad.my.service.ApplicationServiceProvider;
import com.skadisquad.my.service.TeamFilter;
import com.skadisquad.my.views.application.ApplicationSummary;
import com.skadisquad.my.views.application.ApplicationTexts;
import com.skadisquad.my.views.ui.Sq;
import com.svenruppert.functional.result.Result;
import com.vaadin.flow.component.Composite;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static com.skadisquad.my.security.roles.AuthorizationRole.TEAM;

/**
 * The team's list of applications (mockup "Team"): status filter, one row
 * per submitted application, and a detail dialog with the full application
 * — including the voluntary health data, which only the team sees — and
 * the review actions. Drafts never show up here.
 */
@Route(value = TeamView.NAV, layout = MainLayout.class)
@PageTitle("SkadiSquad")
@VisibleFor(TEAM)
public class TeamView extends Composite<Div>
    implements I18nSupport {

  public static final String NAV = "team";

  public static final String ID_GRID = "team-grid";
  public static final String ID_REVIEW = "team-review";
  public static final String ID_ACCEPT = "team-accept";
  public static final String ID_REJECT = "team-reject";
  public static final String ID_NOTE = "team-note";
  public static final String CSS_FILTER_ACTIVE = "sq-chip--active";

  private final Grid<Application> grid = new Grid<>();
  private final Map<TeamFilter, Button> filterButtons = new EnumMap<>(TeamFilter.class);
  private final Paragraph emptyHint = Sq.muted("");
  private TeamFilter filter = TeamFilter.ALL;

  public TeamView() {
    Div filters = new Div();
    filters.addClassName("sq-chips");
    for (TeamFilter option : TeamFilter.values()) {
      Button chip = new Button(filterLabel(option), e -> applyFilter(option));
      chip.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
      chip.addClassName("sq-chip");
      chip.setId("team-filter-" + option.name().toLowerCase(java.util.Locale.ROOT));
      filterButtons.put(option, chip);
      filters.add(chip);
    }

    grid.setId(ID_GRID);
    grid.addClassName("sq-grid");
    grid.addThemeVariants(GridVariant.LUMO_NO_BORDER, GridVariant.LUMO_WRAP_CELL_CONTENT);
    grid.setAllRowsVisible(true);
    grid.addColumn(a -> a.content().contact().name())
        .setHeader(tr("team.column.applicant", "Applicant")).setFlexGrow(2);
    grid.addColumn(a -> ApplicationTexts.formatShort(a.content().scope()))
        .setHeader(tr("team.column.format", "Format")).setFlexGrow(1);
    grid.addColumn(a -> a.content().scope().timeframe())
        .setHeader(tr("team.column.timeframe", "Time frame")).setFlexGrow(1);
    grid.addColumn(a -> ApplicationTexts.status(a.status()))
        .setHeader(tr("team.column.status", "Status")).setFlexGrow(1)
        .setPartNameGenerator(a -> "status-" + a.status().name().toLowerCase(java.util.Locale.ROOT));
    grid.addColumn(ApplicationTexts::healthShort)
        .setHeader(tr("team.column.health", "Health")).setFlexGrow(1);
    grid.addItemClickListener(e -> openDetail(e.getItem()));

    Div gridScroller = new Div(grid);
    gridScroller.addClassName("sq-grid-scroller");

    Div page = new Div(
        Sq.rubric(tr("team.rubric", "Base camp week · Year I")),
        Sq.title(tr("team.title", "Applications")),
        filters,
        gridScroller,
        emptyHint,
        Sq.muted(tr("team.footnote",
            "Voluntary health information is only visible here in the team area.")));
    page.addClassNames(Sq.CSS_WRAP, "sq-page");
    getContent().add(page);
    applyFilter(TeamFilter.ALL);
  }

  private void applyFilter(TeamFilter selected) {
    filter = selected;
    filterButtons.forEach((option, button) -> {
      if (option == selected) {
        button.addClassName(CSS_FILTER_ACTIVE);
      } else {
        button.removeClassName(CSS_FILTER_ACTIVE);
      }
    });
    refresh();
  }

  private void refresh() {
    List<Application> applications = service().forTeam(filter).fold(list -> list, error -> List.of());
    grid.setItems(applications);
    grid.setVisible(!applications.isEmpty());
    emptyHint.setText(tr("team.empty", "No applications in this view yet."));
    emptyHint.setVisible(applications.isEmpty());
  }

  /** Opens the detail dialog for one application. */
  void openDetail(Application application) {
    Dialog dialog = new Dialog();
    dialog.addClassName("sq-dialog");
    dialog.setHeaderTitle(application.content().contact().name());
    dialog.setWidth("min(56rem, 100vw)");

    Span status = new Span(ApplicationTexts.status(application.status()));
    status.addClassName("sq-dialog__status");
    Paragraph submitted = Sq.muted(tr("team.detail.submitted", "Submitted on {0}",
        ApplicationTexts.date(application.submittedAt())));

    TextArea note = new TextArea(tr("team.detail.note", "Note to the applicant (optional)"));
    note.setId(ID_NOTE);
    note.setWidthFull();
    note.setMaxLength(2000);
    note.setValue(application.decisionNote());
    note.setHelperText(tr("team.detail.note.helper",
        "Shown to the applicant together with the decision."));

    dialog.add(new Div(status, submitted), new ApplicationSummary(application.content()), note);

    long owner = application.ownerId();
    Button review = new Button(tr("team.action.review", "In review"),
        e -> apply(dialog, service().startReview(owner)));
    review.setId(ID_REVIEW);
    review.setEnabled(application.status() != ApplicationStatus.IN_REVIEW);
    Button accept = new Button(tr("team.action.accept", "Accept"),
        e -> apply(dialog, service().decide(owner, ApplicationStatus.ACCEPTED, note.getValue())));
    accept.setId(ID_ACCEPT);
    Button reject = new Button(tr("team.action.reject", "Decline"),
        e -> apply(dialog, service().decide(owner, ApplicationStatus.REJECTED, note.getValue())));
    reject.setId(ID_REJECT);
    Button close = new Button(tr("common.close", "Close"), e -> dialog.close());
    close.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
    dialog.getFooter().add(close, review, reject, accept);
    dialog.open();
  }

  private void apply(Dialog dialog, Result<Application, ApplicationError> result) {
    result.peek(updated -> {
      dialog.close();
      refresh();
      Notification n = Notification.show(tr("team.updated", "Status set to \"{0}\".",
          ApplicationTexts.status(updated.status())), 3000, Notification.Position.BOTTOM_CENTER);
      n.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }).peekFailure(error -> {
      Notification n = Notification.show(tr("team.error", "The status could not be changed."),
          4000, Notification.Position.BOTTOM_CENTER);
      n.addThemeVariants(NotificationVariant.LUMO_WARNING);
      refresh();
    });
  }

  private static ApplicationService service() {
    return ApplicationServiceProvider.service();
  }

  private String filterLabel(TeamFilter option) {
    return switch (option) {
      case ALL -> tr("team.filter.ALL", "All");
      case SUBMITTED -> ApplicationTexts.status(ApplicationStatus.SUBMITTED);
      case IN_REVIEW -> ApplicationTexts.status(ApplicationStatus.IN_REVIEW);
      case ACCEPTED -> ApplicationTexts.status(ApplicationStatus.ACCEPTED);
      case REJECTED -> ApplicationTexts.status(ApplicationStatus.REJECTED);
    };
  }
}
