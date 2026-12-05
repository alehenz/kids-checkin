package kidscheckin.fx;

import javafx.collections.FXCollections;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import kidscheckin.controller.ShiftController;
import kidscheckin.model.Room;
import kidscheckin.model.Service;
import kidscheckin.model.enums.Duty;

/** Use case: Check in volunteer. Unlocks the other Sunday operations pages. */
class ShiftPage extends VBox implements Page {

    private final ShiftController controller;
    private final Runnable onShiftStarted;
    private final ComboBox<Service> service = new ComboBox<>();
    private final ComboBox<Duty> duty = new ComboBox<>(FXCollections.observableArrayList(Duty.values()));
    private final ComboBox<Room> room = new ComboBox<>();
    private final Button start = Ui.primary("Start my shift", this::startShift);
    private final Label started = Ui.banner("", "success");

    ShiftPage(ShiftController controller, Runnable onShiftStarted) {
        this.controller = controller;
        this.onShiftStarted = onShiftStarted;
        getStyleClass().add("page");
        duty.setValue(Duty.COUNTER);
        duty.setOnAction(e -> room.setDisable(duty.getValue() != Duty.ROOM));
        room.setDisable(true);
        started.setVisible(false);
        started.setManaged(false);

        GridPane form = Ui.form();
        Ui.field(form, 0, "Service", service);
        Ui.field(form, 1, "Duty", duty);
        Ui.field(form, 2, "Room (room duty)", room);
        VBox card = Ui.card("Start your shift", "Your check-in is recorded so the church always knows "
                + "which adults were with the children.", started, form,
                Ui.row(start, Ui.secondary("Refresh services", () -> Ui.run(this::refresh))));
        card.setMaxWidth(620);
        getChildren().add(card);
    }

    @Override
    public String getTitle() {
        return "My shift";
    }

    @Override
    public String getSubtitle() {
        return "Check in as a volunteer before checking children in or out.";
    }

    @Override
    public void refresh() {
        if (controller.getSession().hasShift()) {
            return; // keep the shift on screen
        }
        service.setItems(FXCollections.observableArrayList(controller.loadOpenServices()));
        if (!service.getItems().isEmpty()) {
            service.setValue(service.getItems().get(0));
        }
        room.setItems(FXCollections.observableArrayList(controller.loadRooms()));
    }

    private void startShift() {
        boolean ok = Ui.run(() -> controller.startShift(service.getValue(), duty.getValue(),
                duty.getValue() == Duty.ROOM ? room.getValue() : null));
        if (ok) {
            service.setDisable(true);
            duty.setDisable(true);
            room.setDisable(true);
            start.setDisable(true);
            started.setText("Shift started. Check in, Check out, Room roster and Report incident are unlocked.");
            started.setVisible(true);
            started.setManaged(true);
            onShiftStarted.run();
        }
    }
}
