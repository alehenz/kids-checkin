package kidscheckin.fx;

import java.util.List;
import javafx.collections.FXCollections;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import kidscheckin.controller.CheckOutController;
import kidscheckin.controller.ShiftController;
import kidscheckin.model.Attendance;
import kidscheckin.model.Room;
import kidscheckin.service.CheckOutService.CodeLookup;

/**
 * Use case: Check out child. USB barcode scanners type the code and press Enter,
 * so the code field's action works the same for scanning and typing.
 */
class CheckOutPage extends VBox implements Page {

    private final CheckOutController controller;
    private final ShiftController shiftController;
    private final ComboBox<Room> room = new ComboBox<>();
    private final TextField code = new TextField();
    private final ListView<Attendance> results = new ListView<>();
    private final Label status = Ui.banner("Scan or type the parent's code.", "info");
    private CodeLookup lookup;

    CheckOutPage(CheckOutController controller, ShiftController shiftController) {
        this.controller = controller;
        this.shiftController = shiftController;
        getStyleClass().add("page");

        code.setPromptText("Pickup code");
        code.setPrefColumnCount(10);
        code.setOnAction(e -> verify());
        HBox scanRow = new HBox(10, Ui.label("Room", "field-label"), room, Ui.label("Code", "field-label"), code,
                Ui.primary("Verify", this::verify));
        scanRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        VBox scanCard = Ui.card("Verify pickup code", null, scanRow, status);

        results.setPrefHeight(220);
        results.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        VBox resultCard = Ui.card("Children released to this code", null, results,
                Ui.row(Ui.primary("Check out selected", this::checkOut), Ui.spacer(),
                        Ui.danger("No valid code (photo ID)", this::override)));
        getChildren().addAll(scanCard, resultCard);
    }

    @Override
    public String getTitle() {
        return "Check out";
    }

    @Override
    public String getSubtitle() {
        return "Release children only to a matching code, or through an approved photo ID override.";
    }

    @Override
    public void refresh() {
        Room keep = room.getValue();
        room.setItems(FXCollections.observableArrayList(shiftController.loadRooms()));
        Room target = keep != null ? keep : controller.getShiftRoom();
        if (target != null) {
            for (Room r : room.getItems()) {
                if (r.getRoomId() == target.getRoomId()) {
                    room.setValue(r);
                }
            }
        }
        code.requestFocus();
    }

    private void verify() {
        results.getItems().clear();
        lookup = null;
        boolean ok = Ui.run(() -> {
            lookup = controller.onCodeEntered(code.getText(), room.getValue());
            results.setItems(FXCollections.observableArrayList(lookup.getChildren()));
            results.getSelectionModel().selectAll();
        });
        setStatus(ok ? "Code verified. Confirm the children leaving, then check out." : "Do not release. "
                + "Rescan once; if it fails again use the photo ID override.", ok ? "success" : "warning");
        code.selectAll();
    }

    private void checkOut() {
        if (lookup == null) {
            Ui.warn("Verify a code first.");
            return;
        }
        List<Attendance> chosen = List.copyOf(results.getSelectionModel().getSelectedItems());
        Ui.run(() -> {
            boolean expired = controller.onCheckOut(lookup, chosen);
            Ui.info("Checked out." + (expired ? " All children under this code are out; the code has expired." : ""));
            results.getItems().clear();
            lookup = null;
            code.clear();
            setStatus("Scan or type the parent's code.", "info");
        });
    }

    /** Alternate flow 2b: release only after photo ID and an admin's approval. */
    private void override() {
        if (room.getValue() == null) {
            Ui.warn("Select the room first.");
            return;
        }
        new OverrideDialog(controller, room.getValue(), !code.getText().isBlank()).open();
        results.getItems().clear();
        lookup = null;
    }

    private void setStatus(String text, String kind) {
        status.setText(text);
        status.getStyleClass().removeAll("banner-info", "banner-success", "banner-warning");
        status.getStyleClass().add("banner-" + kind);
    }
}
