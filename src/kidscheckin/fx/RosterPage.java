package kidscheckin.fx;

import java.util.List;
import javafx.collections.FXCollections;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import kidscheckin.controller.RosterController;
import kidscheckin.model.Attendance;
import kidscheckin.model.Room;
import kidscheckin.service.RosterService;

/** Use cases: View room roster and Undo check-in. */
class RosterPage extends VBox implements Page {

    private static final String ALL = "All rooms";
    private static final String HALLWAY = "Hallway and counter volunteers";

    private final RosterController controller;
    private final ComboBox<Object> roomBox = new ComboBox<>();
    private final ListView<Attendance> children = new ListView<>();
    private final ListView<String> volunteers = new ListView<>();
    private final Label ratio = Ui.banner("", "info");
    private boolean loading;

    RosterPage(RosterController controller) {
        this.controller = controller;
        getStyleClass().add("page");
        roomBox.setOnAction(e -> {
            if (!loading) {
                Ui.run(this::loadRoster);
            }
        });
        VBox top = Ui.card(null, null, Ui.row(Ui.label("Room", "field-label"), roomBox,
                Ui.secondary("Refresh", () -> Ui.run(this::loadRoster))), ratio);

        children.setPrefHeight(320);
        volunteers.setPrefHeight(320);
        VBox kidCard = Ui.card("Children checked in", null, children,
                Ui.row(Ui.danger("Undo selected check-in", this::undo)));
        VBox volCard = Ui.card("Volunteers on duty", null, volunteers);
        HBox lists = new HBox(16, kidCard, volCard);
        HBox.setHgrow(kidCard, Priority.ALWAYS);
        HBox.setHgrow(volCard, Priority.ALWAYS);
        getChildren().addAll(top, lists);
    }

    @Override
    public String getTitle() {
        return "Room roster";
    }

    @Override
    public String getSubtitle() {
        return "Who is in each room right now, children and adults.";
    }

    @Override
    public void refresh() {
        loading = true;
        try {
            Object previous = roomBox.getValue();
            roomBox.getItems().clear();
            roomBox.getItems().add(ALL);
            roomBox.getItems().addAll(controller.loadRooms());
            roomBox.getItems().add(HALLWAY);
            Object target = previous != null ? previous : controller.getShiftRoom();
            roomBox.setValue(ALL);
            for (Object item : roomBox.getItems()) {
                boolean sameRoom = item instanceof Room && target instanceof Room
                        && ((Room) item).getRoomId() == ((Room) target).getRoomId();
                if (sameRoom || item.equals(target)) {
                    roomBox.setValue(item);
                }
            }
        } finally {
            loading = false;
        }
        loadRoster();
    }

    private void loadRoster() {
        Object sel = roomBox.getValue();
        children.getItems().clear();
        volunteers.getItems().clear();
        if (HALLWAY.equals(sel)) {
            volunteers.setItems(FXCollections.observableArrayList(controller.loadVolunteers(null)));
            setRatio("Volunteers without a room assignment.", "info");
            return;
        }
        Room r = sel instanceof Room ? (Room) sel : null;
        children.setItems(FXCollections.observableArrayList(controller.loadChildren(r)));
        if (r == null) {
            setRatio(children.getItems().size() + " children checked in across all rooms.", "info");
            return;
        }
        List<String> adults = controller.loadVolunteers(r);
        volunteers.setItems(FXCollections.observableArrayList(adults));
        String counts = children.getItems().size() + " / " + r.getCapacity() + " children, "
                + adults.size() + " adult(s)";
        if (!children.getItems().isEmpty() && adults.size() < RosterService.MIN_ADULTS_PER_ROOM) {
            setRatio("Two-adult rule not met: " + counts + ".", "warning");
        } else {
            setRatio(counts + ".", "success");
        }
    }

    private void undo() {
        Attendance a = children.getSelectionModel().getSelectedItem();
        if (a == null) {
            Ui.warn("Select a child first.");
            return;
        }
        if (Ui.confirm("Undo the check-in for " + a.getChild() + "?\n\nThe record is kept as Cancelled, "
                + "with your name and the time.")) {
            Ui.run(() -> {
                boolean closed = controller.onUndo(a);
                Ui.info("Check-in undone." + (closed ? " No children remain under the family's code, "
                        + "so the parent tag no longer releases anyone." : ""));
                loadRoster();
            });
        }
    }

    private void setRatio(String text, String kind) {
        ratio.setText(text);
        ratio.getStyleClass().removeAll("banner-info", "banner-success", "banner-warning");
        ratio.getStyleClass().add("banner-" + kind);
    }
}
