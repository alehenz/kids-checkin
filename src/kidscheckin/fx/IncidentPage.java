package kidscheckin.fx;

import javafx.collections.FXCollections;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextArea;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import kidscheckin.controller.IncidentController;
import kidscheckin.model.Attendance;
import kidscheckin.model.Room;
import kidscheckin.model.enums.IncidentType;

/** Use case: Report incident. */
class IncidentPage extends VBox implements Page {

    private static final String NONE = "(none)";

    private final IncidentController controller;
    private final ComboBox<IncidentType> type = new ComboBox<>(FXCollections.observableArrayList(IncidentType.values()));
    private final ComboBox<Object> room = new ComboBox<>();
    private final ComboBox<Object> child = new ComboBox<>();
    private final TextArea description = new TextArea();

    IncidentPage(IncidentController controller) {
        this.controller = controller;
        getStyleClass().add("page");
        description.setPrefRowCount(6);
        description.setWrapText(true);
        description.setPromptText("What happened, who was involved, and what was done.");
        GridPane form = Ui.form();
        Ui.field(form, 0, "Type", type);
        Ui.field(form, 1, "Room", room);
        Ui.field(form, 2, "Child involved", child);
        Ui.field(form, 3, "Description", description);
        VBox card = Ui.card("New incident report", "Admins see every incident in Reports.", form,
                Ui.row(Ui.primary("Submit incident", this::submit)));
        card.setMaxWidth(760);
        getChildren().add(card);
    }

    @Override
    public String getTitle() {
        return "Report incident";
    }

    @Override
    public String getSubtitle() {
        return "Injuries, allergic reactions, behavior, or anything the church should know about.";
    }

    @Override
    public void refresh() {
        room.getItems().setAll(NONE);
        room.getItems().addAll(controller.loadRooms());
        room.setValue(NONE);
        child.getItems().setAll(NONE);
        child.getItems().addAll(controller.loadChildren());
        child.setValue(NONE);
        type.setValue(null);
    }

    private void submit() {
        Room r = room.getValue() instanceof Room ? (Room) room.getValue() : null;
        Attendance a = child.getValue() instanceof Attendance ? (Attendance) child.getValue() : null;
        if (Ui.run(() -> controller.onReport(r, a, type.getValue(), description.getText()),
                "Incident recorded. Admins will see it in Reports.")) {
            description.clear();
            type.setValue(null);
        }
    }
}
