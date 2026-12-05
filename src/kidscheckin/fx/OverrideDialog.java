package kidscheckin.fx;

import java.util.List;
import javafx.collections.FXCollections;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ListView;
import javafx.scene.control.PasswordField;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import kidscheckin.controller.CheckOutController;
import kidscheckin.model.Attendance;
import kidscheckin.model.Household;
import kidscheckin.model.Room;

/** Alternate flow 2b: no valid code. Photo ID name check, then an admin approves in person. */
class OverrideDialog {

    private final CheckOutController controller;
    private final Room room;
    private final boolean codeWasTyped;

    OverrideDialog(CheckOutController controller, Room room, boolean codeWasTyped) {
        this.controller = controller;
        this.room = room;
        this.codeWasTyped = codeWasTyped;
    }

    void open() {
        TextField search = new TextField();
        search.setPromptText("Any family member's name");
        ListView<Household> families = new ListView<>();
        families.setPrefHeight(150);
        ListView<Attendance> kids = new ListView<>();
        kids.setPrefHeight(150);
        kids.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);

        Runnable find = () -> Ui.run(() -> {
            families.setItems(FXCollections.observableArrayList(controller.onSearchFamily(search.getText())));
            kids.getItems().clear();
            if (families.getItems().size() == 1) {
                families.getSelectionModel().select(0);
            }
        });
        search.setOnAction(e -> find.run());
        families.getSelectionModel().selectedItemProperty().addListener((o, old, h) -> {
            kids.getItems().clear();
            if (h != null) {
                Ui.run(() -> {
                    List<Attendance> list = controller.onFamilySelected(h, room);
                    kids.setItems(FXCollections.observableArrayList(list));
                    kids.getSelectionModel().selectAll();
                });
            }
        });

        TextField nameOnId = new TextField();
        CheckBox wrongCode = new CheckBox("A code was presented but did not match");
        wrongCode.setSelected(codeWasTyped);
        TextField approver = new TextField();
        PasswordField approverPassword = new PasswordField();
        TextField note = new TextField();
        GridPane form = Ui.form();
        Ui.field(form, 0, "Full name on photo ID", nameOnId);
        Ui.field(form, 1, "", wrongCode);
        Ui.field(form, 2, "Admin username", approver);
        Ui.field(form, 3, "Admin password", approverPassword);
        Ui.field(form, 4, "Note (optional)", note);

        HBox.setHgrow(search, Priority.ALWAYS);
        HBox lists = new HBox(12, labeled("Families", families), labeled("Children in " + room.getName(), kids));
        VBox content = new VBox(12, new HBox(10, search, Ui.secondary("Find", find)), lists,
                Ui.label("A second person, an admin, must approve in person.", "card-hint"), form);

        boolean released = new FormDialog("Release without a valid code",
                "The ID name is checked against guardians, the pickup list and the do-not-release list. "
                + "Refusals are recorded as incidents.", content,
                () -> {
                    boolean expired = controller.onOverrideCheckOut(families.getSelectionModel().getSelectedItem(),
                            List.copyOf(kids.getSelectionModel().getSelectedItems()), nameOnId.getText(),
                            wrongCode.isSelected(), approver.getText(), approverPassword.getText().toCharArray(),
                            note.getText(), room);
                    approverPassword.clear();
                    if (expired) {
                        Ui.info("The family's code has expired: all their children are out.");
                    }
                }).open();
        if (released) {
            Ui.info("Released and recorded as an approved override.");
        }
    }

    private static VBox labeled(String title, javafx.scene.Node node) {
        VBox box = new VBox(6, Ui.label(title, "field-label"), node);
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }
}
