package kidscheckin.fx;

import java.util.ArrayList;
import java.util.List;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import kidscheckin.controller.CheckInController;
import kidscheckin.model.ChildForm;
import kidscheckin.model.Household;
import kidscheckin.service.BusinessRuleException;

/** Alternate flow 1a: Register family at counter. Minimum safety data only. */
class CounterRegistrationDialog {

    private final CheckInController controller;
    private Household created;

    CounterRegistrationDialog(CheckInController controller) {
        this.controller = controller;
    }

    /** Returns the new household, or null if the volunteer cancelled. */
    Household open() {
        TextField family = new TextField();
        TextField first = new TextField();
        TextField last = new TextField();
        TextField phone = new TextField();
        TextField email = new TextField();
        last.textProperty().addListener((o, old, v) -> family.setText(v));
        GridPane guardian = Ui.form();
        Ui.field(guardian, 0, "Guardian first name", first);
        Ui.field(guardian, 1, "Guardian last name", last);
        Ui.field(guardian, 2, "Family name", family);
        Ui.field(guardian, 3, "Phone", phone);
        Ui.field(guardian, 4, "Email (optional)", email);

        List<ChildForm> kids = new ArrayList<>();
        ListView<String> kidNames = new ListView<>();
        kidNames.setPrefHeight(90);
        ChildFormPane childForm = new ChildFormPane();
        CheckBox consent = new CheckBox("Parent consents to storing this care information (entered by me)");

        Runnable addChild = () -> Ui.run(() -> {
            ChildForm f = childForm.getForm();
            if (f.firstName == null || f.firstName.isBlank() || f.dob == null) {
                throw new BusinessRuleException("Child first name and date of birth are required.");
            }
            kids.add(f);
            kidNames.getItems().add(f.firstName + " " + f.lastName + "  (" + f.dob + ")");
            childForm.clear();
            childForm.setLastName(last.getText());
        });

        VBox left = new VBox(12, Ui.label("Guardian", "card-title"), guardian,
                Ui.label("Children to register", "card-title"), kidNames);
        VBox right = new VBox(12, Ui.label("Child", "card-title"), childForm,
                Ui.row(Ui.secondary("Add child to list", addChild)));
        HBox columns = new HBox(24, left, right);
        VBox content = new VBox(14, columns, consent);

        new FormDialog("Register family at counter",
                "Minimum data for today's safety. The parent can complete the rest later.", content,
                () -> created = controller.onRegisterAtCounter(family.getText(), first.getText(), last.getText(),
                        phone.getText(), email.getText(), kids, consent.isSelected())).open();
        return created;
    }
}
