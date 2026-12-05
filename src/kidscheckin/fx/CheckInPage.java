package kidscheckin.fx;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import javafx.collections.FXCollections;
import javafx.scene.control.ListView;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import kidscheckin.controller.CheckInController;
import kidscheckin.model.Child;
import kidscheckin.model.Household;
import kidscheckin.model.Room;
import kidscheckin.service.CheckInResult;

/** Use case: Check in child, with counter registration (1a) and reprint (6a). */
class CheckInPage extends VBox implements Page {

    private final CheckInController controller;
    private final TextField search = new TextField();
    private final ListView<Household> families = new ListView<>();
    private final ListView<Child> children = new ListView<>();
    private final TextArea careAlerts = new TextArea();

    CheckInPage(CheckInController controller) {
        this.controller = controller;
        getStyleClass().add("page");

        search.setPromptText("Any family member's name: parent, child or family name");
        search.setOnAction(e -> doSearch());
        HBox.setHgrow(search, Priority.ALWAYS);
        HBox searchRow = new HBox(10, search, Ui.primary("Search", this::doSearch),
                Ui.secondary("Register new family", this::registerFamily));
        VBox searchCard = Ui.card(null, null, searchRow);

        families.setPrefHeight(260);
        families.getSelectionModel().selectedItemProperty().addListener((o, old, h) -> showChildren(h));
        children.setPrefHeight(260);
        children.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        children.getSelectionModel().getSelectedItems().addListener(
                (javafx.collections.ListChangeListener<Child>) c -> showCareAlerts());
        VBox familyCard = Ui.card("Families", null, families);
        VBox childCard = Ui.card("Children attending today", "Ctrl+click to select several.", children);
        HBox lists = new HBox(16, familyCard, childCard);
        HBox.setHgrow(familyCard, Priority.ALWAYS);
        HBox.setHgrow(childCard, Priority.ALWAYS);

        careAlerts.setEditable(false);
        careAlerts.setPrefRowCount(5);
        careAlerts.setWrapText(true);
        VBox alertCard = Ui.card("Care alerts", "Confirm these with the parent. Only allergies print on the tag.",
                careAlerts, Ui.row(Ui.primary("Check in selected children", this::checkIn),
                        Ui.secondary("Reprint tags", this::reprint)));

        getChildren().addAll(searchCard, lists, alertCard);
    }

    @Override
    public String getTitle() {
        return "Check in";
    }

    @Override
    public String getSubtitle() {
        return "Find the family, select today's children, confirm care alerts, print tags.";
    }

    private void doSearch() {
        Ui.run(() -> {
            List<Household> result = controller.onSearch(search.getText());
            families.setItems(FXCollections.observableArrayList(result));
            children.getItems().clear();
            careAlerts.clear();
            if (result.isEmpty()) {
                if (Ui.confirm("No family found. Confirm with the parent that they have not registered "
                        + "before.\n\nRegister them now?")) {
                    registerFamily();
                }
            } else if (result.size() == 1) {
                families.getSelectionModel().select(0);
            }
        });
    }

    private void showChildren(Household h) {
        children.setItems(FXCollections.observableArrayList(h == null ? List.of() : h.getChildren()));
        careAlerts.clear();
    }

    /** Volunteers see full care details on screen; the printed tag only shows a flag. */
    private void showCareAlerts() {
        StringBuilder sb = new StringBuilder();
        for (Child c : children.getSelectionModel().getSelectedItems()) {
            if (c == null) {
                continue;
            }
            sb.append(c.getFullName()).append(" (age ").append(c.getAgeOn(LocalDate.now())).append(")\n");
            sb.append("   Allergies: ").append(c.hasAllergies() ? c.getAllergies() : "none listed").append('\n');
            if (c.getDisability() != null && !c.getDisability().isBlank()) {
                sb.append("   Needs: ").append(c.getDisability()).append('\n');
            }
            if (c.getCareNotes() != null && !c.getCareNotes().isBlank()) {
                sb.append("   Care notes: ").append(c.getCareNotes()).append('\n');
            }
        }
        careAlerts.setText(sb.toString());
    }

    private void checkIn() {
        Ui.run(() -> {
            CheckInResult result = controller.onCheckIn(families.getSelectionModel().getSelectedItem(),
                    List.copyOf(children.getSelectionModel().getSelectedItems()));
            StringBuilder sb = new StringBuilder("Tags printed (see the Output window).\n\n");
            for (Map.Entry<Child, Room> e : result.getAssignments().entrySet()) {
                sb.append(e.getKey().getFullName()).append("  ->  ").append(e.getValue().getName()).append('\n');
            }
            sb.append("\nPickup code: ").append(result.getCode().getCode());
            Ui.info(sb.toString());
            children.getSelectionModel().clearSelection();
        });
    }

    /** Alternate flow 6a. The parent must be present: a reprinted parent tag can release children. */
    private void reprint() {
        Household h = families.getSelectionModel().getSelectedItem();
        if (h == null) {
            Ui.warn("Select the family first.");
            return;
        }
        if (Ui.confirm("Reprint all tags for " + h.getName() + "?\n\nOnly reprint with the parent at the "
                + "counter, and discard any partly printed tags.")) {
            Ui.run(() -> Ui.info("Reprinted " + controller.onReprint(h)
                    + " child tag(s) and the parent tag (see the Output window)."));
        }
    }

    /** Alternate flow 1a: register at the counter, then return to step 3 (select children). */
    private void registerFamily() {
        Household created = new CounterRegistrationDialog(controller).open();
        if (created != null) {
            families.setItems(FXCollections.observableArrayList(created));
            families.getSelectionModel().select(0);
            children.getSelectionModel().selectAll();
        }
    }
}
