package kidscheckin.fx;

import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.layout.VBox;
import kidscheckin.controller.OnboardingController;
import kidscheckin.model.enums.WorkRequestStatus;
import kidscheckin.model.workrequest.InterviewRequest;
import kidscheckin.model.workrequest.OnboardingStatus;
import kidscheckin.model.workrequest.WorkRequest;

/** The applicant's side of onboarding: apply, police check, consent to share, confirm interview. */
class VolunteeringPage extends VBox implements Page {

    private final OnboardingController controller;
    private final TextArea statusText = new TextArea();
    private final Label approved = Ui.banner("You are an approved volunteer.", "success");
    private final TableView<WorkRequest> table = Ui.workRequestTable();
    private OnboardingStatus status;

    VolunteeringPage(OnboardingController controller) {
        this.controller = controller;
        getStyleClass().add("page");
        statusText.setEditable(false);
        statusText.setPrefRowCount(6);
        statusText.getStyleClass().add("status-text");

        VBox steps = Ui.card("My onboarding steps",
                "Police check results go to you first. The church sees them only if you consent.",
                approved, statusText,
                Ui.row(Ui.secondary("Apply to volunteer", this::apply),
                       Ui.primary("Submit police check", this::submitCheck),
                       Ui.secondary("Consent to share result", this::consent),
                       Ui.secondary("Confirm interview", this::confirmInterview)));
        table.setPrefHeight(240);
        getChildren().addAll(steps, Ui.grow(Ui.card("My work requests", null, table)));
    }

    @Override
    public String getTitle() {
        return "Volunteering";
    }

    @Override
    public String getSubtitle() {
        return "Your path to serving in the kids ministry.";
    }

    @Override
    public void refresh() {
        status = controller.loadMyStatus();
        statusText.setText(status.describeForApplicant());
        boolean isApproved = controller.getMe().isApprovedVolunteer();
        approved.setVisible(isApproved);
        approved.setManaged(isApproved);
        Ui.setRequests(table, controller.loadMyRequests());
    }

    private void apply() {
        Ui.prompt("Apply to volunteer", "Why would you like to serve in the kids ministry?")
                .ifPresent(msg -> after(Ui.run(() -> controller.onApply(msg),
                        "Application sent to the pastoral office.")));
    }

    private void submitCheck() {
        CheckBox consentBox = new CheckBox("I consent to a vulnerable sector check");
        CheckBox feeBox = new CheckBox("I have paid the police check fee");
        String code = controller.getChurchCode();
        VBox content = new VBox(10, Ui.label("Church organization code: " + (code == null ? "(not set)" : code),
                "field-label"), consentBox, feeBox);
        after(new FormDialog("Submit to Metro Police Service", "Results usually take about a month.", content,
                () -> controller.onSubmitPoliceCheck(feeBox.isSelected(), consentBox.isSelected())).open());
    }

    private void consent() {
        if (Ui.confirm("Allow the police to release your result directly to the church?\n\n"
                + "The church receives only what the police release, never a copy you upload.")) {
            after(Ui.run(controller::onConsentToDisclose,
                    "Consent sent. The police will release the result to the church."));
        }
    }

    private void confirmInterview() {
        InterviewRequest i = status == null ? null : status.getInterview();
        if (i == null || i.getStatus() != WorkRequestStatus.SCHEDULED) {
            Ui.warn("You have no scheduled interview to confirm.");
            return;
        }
        after(Ui.run(() -> controller.onConfirmInterview(i), "Interview confirmed."));
    }

    private void after(boolean changed) {
        if (changed) {
            Ui.run(this::refresh);
        }
    }
}
