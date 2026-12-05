package kidscheckin.fx;

import java.util.ArrayList;
import java.util.List;
import javafx.collections.FXCollections;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListView;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import kidscheckin.controller.FamilyAdminController;
import kidscheckin.model.Child;
import kidscheckin.model.Household;
import kidscheckin.model.Person;
import kidscheckin.model.workrequest.RemovalRequest;
import kidscheckin.model.workrequest.WorkRequest;

/** Pastor-only: removal requests, deactivate/reactivate, permanent delete, and merge duplicates. */
class FamilyRecordsPage extends VBox implements Page {

    private final FamilyAdminController controller;
    private final TableView<WorkRequest> queue = Ui.workRequestTable();
    private final TextField search = new TextField();
    private final ListView<Household> families = new ListView<>();
    private final ListView<Child> children = new ListView<>();
    private final ListView<Person> guardians = new ListView<>();

    FamilyRecordsPage(FamilyAdminController controller) {
        this.controller = controller;
        getStyleClass().add("page");

        queue.setPrefHeight(140);
        VBox queueCard = Ui.card("Removal requests from families",
                "Accepting deactivates the record. History is never deleted.", queue,
                Ui.row(Ui.primary("Accept", this::acceptRemoval), Ui.secondary("Decline", this::declineRemoval)));

        search.setPromptText("Any family member's name (includes inactive and merged families)");
        search.setOnAction(e -> doSearch());
        HBox.setHgrow(search, Priority.ALWAYS);
        VBox searchCard = Ui.card(null, null, new HBox(10, search, Ui.primary("Search", this::doSearch),
                Ui.secondary("Merge selected family into...", this::merge)));

        families.setPrefHeight(260);
        families.getSelectionModel().selectedItemProperty().addListener((o, old, h) -> Ui.run(this::loadFamily));
        children.setPrefHeight(260);
        guardians.setPrefHeight(260);
        VBox familyCard = Ui.card("Families", null, families);
        VBox childCard = Ui.card("Children", null, children, Ui.row(
                Ui.secondary("Deactivate", this::deactivateChild),
                Ui.secondary("Reactivate", () -> act(() -> controller.onReactivateChild(child()))),
                Ui.danger("Delete", this::deleteChild)));
        VBox guardianCard = Ui.card("Guardians", null, guardians, Ui.row(
                Ui.secondary("Deactivate", this::deactivateGuardian),
                Ui.secondary("Reactivate", () -> act(() -> controller.onReactivateGuardian(guardian()))),
                Ui.danger("Delete", this::deleteGuardian)));
        HBox lists = new HBox(16, familyCard, childCard, guardianCard);
        for (VBox v : new VBox[] {familyCard, childCard, guardianCard}) {
            HBox.setHgrow(v, Priority.ALWAYS);
            v.setPrefWidth(300);
        }
        getChildren().addAll(queueCard, searchCard, lists);
    }

    @Override
    public String getTitle() {
        return "Family records";
    }

    @Override
    public String getSubtitle() {
        return "Deactivate, reactivate, delete records with no history, and merge duplicate families.";
    }

    @Override
    public void refresh() {
        Ui.setRequests(queue, new ArrayList<WorkRequest>(controller.loadRemovalQueue()));
    }

    private void doSearch() {
        Ui.run(() -> {
            families.setItems(FXCollections.observableArrayList(controller.onSearch(search.getText())));
            children.getItems().clear();
            guardians.getItems().clear();
        });
    }

    private void loadFamily() {
        children.getItems().clear();
        guardians.getItems().clear();
        Household h = families.getSelectionModel().getSelectedItem();
        if (h != null) {
            children.setItems(FXCollections.observableArrayList(controller.loadChildren(h)));
            guardians.setItems(FXCollections.observableArrayList(controller.loadMembers(h)));
        }
    }

    private void acceptRemoval() {
        RemovalRequest r = selectedRequest();
        if (r != null) {
            Ui.prompt("Accept removal", "Note for the family (optional):")
                    .ifPresent(note -> act(() -> controller.onAcceptRemoval(r, note)));
        }
    }

    private void declineRemoval() {
        RemovalRequest r = selectedRequest();
        if (r != null) {
            Ui.prompt("Decline removal", "Reason, shared with the family:")
                    .ifPresent(reason -> act(() -> controller.onDeclineRemoval(r, reason)));
        }
    }

    private void deactivateChild() {
        Child c = selectedOrWarn(children.getSelectionModel().getSelectedItem(), "Select a child.");
        if (c != null) {
            Ui.prompt("Deactivate child", "Reason for deactivating " + c.getFullName() + ":")
                    .ifPresent(reason -> act(() -> controller.onDeactivateChild(c, reason)));
        }
    }

    private void deleteChild() {
        Child c = selectedOrWarn(children.getSelectionModel().getSelectedItem(), "Select a child.");
        if (c != null && Ui.confirm("Permanently delete " + c.getFullName() + "?\n\nOnly allowed when the "
                + "child has no history.")) {
            act(() -> controller.onDeleteChild(c));
        }
    }

    private void deactivateGuardian() {
        Person p = selectedOrWarn(guardians.getSelectionModel().getSelectedItem(), "Select a guardian.");
        if (p != null) {
            Ui.prompt("Deactivate guardian", "Reason for deactivating " + p.getFullName() + ":")
                    .ifPresent(reason -> act(() -> controller.onDeactivateGuardian(p, reason)));
        }
    }

    private void deleteGuardian() {
        Person p = selectedOrWarn(guardians.getSelectionModel().getSelectedItem(), "Select a guardian.");
        if (p != null && Ui.confirm("Permanently delete " + p.getFullName() + "?\n\nOnly allowed when they "
                + "have no history.")) {
            act(() -> controller.onDeleteGuardian(p));
        }
    }

    private void merge() {
        Household duplicate = families.getSelectionModel().getSelectedItem();
        if (duplicate == null || families.getItems().size() < 2) {
            Ui.warn("Search so both families are listed, then select the DUPLICATE.");
            return;
        }
        List<Household> others = new ArrayList<>();
        for (Household h : families.getItems()) {
            if (h.getHouseholdId() != duplicate.getHouseholdId()) {
                others.add(h);
            }
        }
        ComboBox<Household> keep = new ComboBox<>(FXCollections.observableArrayList(others));
        keep.setValue(others.get(0));
        VBox content = new VBox(10, Ui.label("Move children, guardians, pickup list and codes from \""
                + duplicate + "\" into:", "muted"), keep);
        new FormDialog("Merge families", "The duplicate is marked Merged, never deleted.", content,
                () -> controller.onMerge(duplicate, keep.getValue()))
                .openAndThen(() -> {
                    Ui.info("Merged. Remove any duplicate child or guardian records that came across.");
                    doSearch();
                });
    }

    private RemovalRequest selectedRequest() {
        WorkRequest r = queue.getSelectionModel().getSelectedItem();
        if (!(r instanceof RemovalRequest)) {
            Ui.warn("Select a removal request first.");
            return null;
        }
        return (RemovalRequest) r;
    }

    private Child child() {
        return children.getSelectionModel().getSelectedItem();
    }

    private Person guardian() {
        return guardians.getSelectionModel().getSelectedItem();
    }

    private static <T> T selectedOrWarn(T item, String message) {
        if (item == null) {
            Ui.warn(message);
        }
        return item;
    }

    private void act(Runnable action) {
        if (Ui.run(action)) {
            Ui.run(this::loadFamily);
            Ui.run(this::refresh);
        }
    }
}
