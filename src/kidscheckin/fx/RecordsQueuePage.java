package kidscheckin.fx;

import java.util.ArrayList;
import java.util.List;
import javafx.collections.FXCollections;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import kidscheckin.controller.PoliceController;
import kidscheckin.model.Person;
import kidscheckin.model.enums.CheckResult;
import kidscheckin.model.workrequest.WorkRequest;

/** Metro Police Service: Records Check Unit work queue. Actions depend on clerk or supervisor role. */
class RecordsQueuePage extends VBox implements Page {

    private final PoliceController controller;
    private final TableView<WorkRequest> table = Ui.workRequestTable();
    private final CheckBox openOnly = new CheckBox("Open only");
    private final CheckBox mineOnly = new CheckBox("Assigned to me");
    private final ComboBox<Person> clerks = new ComboBox<>();

    RecordsQueuePage(PoliceController controller) {
        this.controller = controller;
        getStyleClass().add("page");
        openOnly.setSelected(true);
        openOnly.setOnAction(e -> Ui.run(this::refresh));
        mineOnly.setOnAction(e -> Ui.run(this::refresh));
        table.setPrefHeight(340);

        HBox actions = new HBox(10);
        if (controller.isSupervisor()) {
            clerks.setPromptText("Choose clerk");
            actions.getChildren().addAll(clerks,
                    Ui.secondary("Assign to clerk", () -> act(() -> controller.onAssign(selected(), clerks.getValue()))),
                    Ui.primary("Release result to applicant", () -> act(() -> controller.onRelease(selected()))));
        }
        if (controller.isClerk()) {
            actions.getChildren().add(Ui.primary("Complete check", this::complete));
        }
        actions.getChildren().add(Ui.secondary("Process disclosure to church",
                () -> act(() -> controller.onProcessDisclosure(selected()))));

        VBox card = Ui.grow(Ui.card("Records Check Unit queue", controller.isSupervisor()
                ? "Assign checks, review completed results, and release them to applicants."
                : "Complete the checks assigned to you.", Ui.row(openOnly, mineOnly), table, actions));
        getChildren().add(card);
    }

    @Override
    public String getTitle() {
        return "Records queue";
    }

    @Override
    public String getSubtitle() {
        return "Vulnerable sector checks and disclosure consents. Simulates the police service's own portal.";
    }

    @Override
    public void refresh() {
        if (controller.isSupervisor()) {
            clerks.setItems(FXCollections.observableArrayList(controller.loadClerks()));
        }
        List<WorkRequest> rows = new ArrayList<>();
        for (WorkRequest r : controller.loadQueue()) {
            if (openOnly.isSelected() && !r.isOpen()) {
                continue;
            }
            if (mineOnly.isSelected() && (r.getAssignedTo() == null || r.getAssignedTo() != controller.myId())) {
                continue;
            }
            rows.add(r);
        }
        Ui.setRequests(table, rows);
    }

    private void complete() {
        WorkRequest r = selected();
        if (r == null) {
            Ui.warn("Select a check first.");
            return;
        }
        ComboBox<CheckResult> result = new ComboBox<>(FXCollections.observableArrayList(CheckResult.values()));
        TextArea notes = new TextArea();
        notes.setPrefRowCount(4);
        notes.setWrapText(true);
        GridPane form = Ui.form();
        Ui.field(form, 0, "Result", result);
        Ui.field(form, 1, "Clerk notes", notes);
        new FormDialog("Complete check #" + r.getRequestId(), r.getSummary(), form,
                () -> controller.onComplete(r, result.getValue(), notes.getText()))
                .openAndThen(() -> Ui.run(this::refresh));
    }

    private WorkRequest selected() {
        return table.getSelectionModel().getSelectedItem();
    }

    private void act(Runnable action) {
        if (Ui.run(action)) {
            Ui.run(this::refresh);
        }
    }
}
