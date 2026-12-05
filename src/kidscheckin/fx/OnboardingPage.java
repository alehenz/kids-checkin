package kidscheckin.fx;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import javafx.collections.FXCollections;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.ListView;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import kidscheckin.controller.AdminController;
import kidscheckin.controller.OnboardingController;
import kidscheckin.model.Person;
import kidscheckin.model.enums.ClearanceStatus;
import kidscheckin.model.enums.InterviewOutcome;
import kidscheckin.model.enums.WorkRequestStatus;
import kidscheckin.model.workrequest.OnboardingStatus;
import kidscheckin.model.workrequest.VolunteerApplicationRequest;
import kidscheckin.model.workrequest.WorkRequest;
import kidscheckin.service.BusinessRuleException;

/** The pastor's side: application queue, interview scheduling, and the gated approval. */
class OnboardingPage extends VBox implements Page {

    private final OnboardingController controller;
    private final AdminController adminController;
    private final TableView<WorkRequest> queue = Ui.workRequestTable();
    private final ListView<Person> pending = new ListView<>();
    private final TextArea statusText = new TextArea();
    private final DatePicker date = Ui.datePicker();
    private final TextField time = new TextField("19:00");
    private OnboardingStatus selected;

    OnboardingPage(OnboardingController controller, AdminController adminController) {
        this.controller = controller;
        this.adminController = adminController;
        getStyleClass().add("page");

        queue.setPrefHeight(170);
        VBox queueCard = Ui.card("Volunteer applications", "Pastoral Office work queue: open applications.",
                queue, Ui.row(Ui.primary("Accept", this::accept), Ui.secondary("Decline", this::decline)));

        pending.setPrefWidth(240);
        pending.setPrefHeight(300);
        pending.getSelectionModel().selectedItemProperty().addListener((o, old, p) -> Ui.run(this::showStatus));
        VBox pendingCard = Ui.card("Pending volunteers", null, pending);

        statusText.setEditable(false);
        statusText.setPrefRowCount(8);
        statusText.getStyleClass().add("status-text");
        date.setValue(LocalDate.now().plusDays(3));
        time.setPrefColumnCount(5);
        GridPane interview = Ui.form();
        Ui.field(interview, 0, "Interview date", date);
        Ui.field(interview, 1, "Time (HH:MM)", time);
        VBox statusCard = Ui.card("Onboarding status", "The church sees a police result only after the police "
                + "disclose it with the volunteer's consent.", statusText, interview,
                Ui.row(Ui.secondary("Schedule interview", this::schedule),
                       Ui.secondary("Record outcome", this::recordOutcome),
                       Ui.secondary("Cancel interview", this::cancelInterview)),
                Ui.row(Ui.primary("Approve volunteer", this::approve), Ui.danger("Reject", this::reject)));
        HBox bottom = new HBox(16, pendingCard, statusCard);
        HBox.setHgrow(statusCard, Priority.ALWAYS);
        getChildren().addAll(queueCard, bottom);
    }

    @Override
    public String getTitle() {
        return "Volunteer onboarding";
    }

    @Override
    public String getSubtitle() {
        return "Applications, police check progress, interviews and approval.";
    }

    @Override
    public void refresh() {
        List<WorkRequest> open = new ArrayList<>();
        for (WorkRequest r : controller.loadPastoralQueue()) {
            if (r instanceof VolunteerApplicationRequest && r.getStatus() == WorkRequestStatus.SUBMITTED) {
                open.add(r);
            }
        }
        Ui.setRequests(queue, open);
        Person keep = pending.getSelectionModel().getSelectedItem();
        pending.setItems(FXCollections.observableArrayList(adminController.loadVolunteers(ClearanceStatus.PENDING)));
        if (keep != null) {
            for (Person p : pending.getItems()) {
                if (p.getPersonId() == keep.getPersonId()) {
                    pending.getSelectionModel().select(p);
                }
            }
        }
        showStatus();
    }

    private void showStatus() {
        Person v = pending.getSelectionModel().getSelectedItem();
        if (v == null) {
            selected = null;
            statusText.setText("Select a pending volunteer.");
            return;
        }
        selected = controller.loadStatusOf(v);
        statusText.setText(v.getFullName() + "\n\n" + selected.describeForChurch());
    }

    private void accept() {
        WorkRequest r = queue.getSelectionModel().getSelectedItem();
        if (!(r instanceof VolunteerApplicationRequest)) {
            Ui.warn("Select an application in the queue.");
            return;
        }
        Ui.prompt("Accept application", "Message to the applicant (optional):")
                .ifPresent(reply -> act(() -> controller.onAccept((VolunteerApplicationRequest) r, reply)));
    }

    private void decline() {
        WorkRequest r = queue.getSelectionModel().getSelectedItem();
        if (!(r instanceof VolunteerApplicationRequest)) {
            Ui.warn("Select an application in the queue.");
            return;
        }
        Ui.prompt("Decline application", "Reason, shared with the applicant:")
                .ifPresent(reason -> act(() -> controller.onDecline((VolunteerApplicationRequest) r, reason)));
    }

    private void schedule() {
        Person v = requireVolunteer();
        if (v == null) {
            return;
        }
        act(() -> {
            LocalDate d = Ui.dateOf(date, "Interview date");
            if (d == null) {
                throw new BusinessRuleException("Choose the interview date.");
            }
            controller.onScheduleInterview(v, LocalDateTime.of(d, parseTime(time.getText())), null);
        });
    }

    private void recordOutcome() {
        if (requireVolunteer() == null) {
            return;
        }
        ComboBox<InterviewOutcome> outcome = new ComboBox<>(FXCollections.observableArrayList(InterviewOutcome.values()));
        TextArea notes = new TextArea();
        notes.setPrefRowCount(4);
        notes.setWrapText(true);
        GridPane form = Ui.form();
        Ui.field(form, 0, "Outcome", outcome);
        Ui.field(form, 1, "Notes", notes);
        new FormDialog("Interview outcome", null, form, () -> controller.onCompleteInterview(
                selected == null ? null : selected.getInterview(), outcome.getValue(), notes.getText()))
                .openAndThen(() -> Ui.run(this::refresh));
    }

    private void cancelInterview() {
        if (requireVolunteer() != null && Ui.confirm("Cancel this interview?")) {
            act(() -> controller.onCancelInterview(selected == null ? null : selected.getInterview()));
        }
    }

    private void approve() {
        Person v = requireVolunteer();
        if (v != null) {
            if (Ui.run(() -> adminController.onReview(v, true, null),
                    v.getFullName() + " is approved and can now start shifts.")) {
                Ui.run(this::refresh);
            }
        }
    }

    private void reject() {
        Person v = requireVolunteer();
        if (v != null && Ui.confirm("Reject " + v.getFullName() + "?")) {
            act(() -> adminController.onReview(v, false, null));
        }
    }

    private Person requireVolunteer() {
        Person v = pending.getSelectionModel().getSelectedItem();
        if (v == null) {
            Ui.warn("Select a pending volunteer.");
        }
        return v;
    }

    private void act(Runnable action) {
        if (Ui.run(action)) {
            Ui.run(this::refresh);
        }
    }

    private static LocalTime parseTime(String text) {
        try {
            return LocalTime.parse(text.trim());
        } catch (DateTimeParseException | NullPointerException e) {
            throw new BusinessRuleException("Time must be HH:MM in 24-hour format, for example 19:00.");
        }
    }
}
