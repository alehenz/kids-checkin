package kidscheckin.fx;

import javafx.collections.FXCollections;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import kidscheckin.controller.FamilyController;
import kidscheckin.model.Child;
import kidscheckin.model.Household;
import kidscheckin.model.Person;

/** Parent use cases: Update profiles, Register child, add a guardian, request removal. */
class FamilyPage extends VBox implements Page {

    private final FamilyController controller;
    private final TextField familyName = new TextField();
    private final TextField address = new TextField();
    private final ListView<Person> guardians = new ListView<>();
    private final ListView<Child> children = new ListView<>();
    private final ChildFormPane childForm = new ChildFormPane();
    private final CheckBox consent = new CheckBox("I consent to storing my child's care information");

    FamilyPage(FamilyController controller) {
        this.controller = controller;
        getStyleClass().add("page");

        GridPane details = Ui.form();
        Ui.field(details, 0, "Family name", familyName);
        Ui.field(details, 1, "Address", address);
        VBox familyCard = Ui.card("Family details", null, details,
                Ui.row(Ui.primary("Save details", () -> Ui.run(() -> controller.onSaveHousehold(
                        familyName.getText(), address.getText()), "Family details saved."))));

        guardians.setPrefHeight(120);
        VBox guardianCard = Ui.card("Guardians", "Every guardian can pick up the children.", guardians,
                Ui.row(Ui.secondary("Add guardian", this::addGuardian),
                       Ui.secondary("Ask pastor to remove", this::requestGuardianRemoval)));
        HBox top = new HBox(16, familyCard, guardianCard);
        HBox.setHgrow(familyCard, Priority.ALWAYS);
        HBox.setHgrow(guardianCard, Priority.ALWAYS);
        familyCard.setPrefWidth(500);
        guardianCard.setPrefWidth(400);

        children.setPrefWidth(240);
        children.setPrefHeight(320);
        children.getSelectionModel().selectedItemProperty().addListener((obs, old, c) -> {
            if (c != null) {
                childForm.setChild(c);
            }
        });
        VBox childList = Ui.card("Children", null, children,
                Ui.secondary("New child", this::newChild),
                Ui.secondary("Ask pastor to remove", this::requestChildRemoval));
        VBox formCard = Ui.card("Child details", "Allergies print on tags; other needs stay private to volunteers.",
                childForm, Ui.row(consent, Ui.spacer(), Ui.primary("Save child", this::saveChild)));
        HBox bottom = new HBox(16, childList, formCard);
        HBox.setHgrow(formCard, Priority.ALWAYS);

        getChildren().addAll(top, bottom);
    }

    @Override
    public String getTitle() {
        return "Family & children";
    }

    @Override
    public String getSubtitle() {
        return "Your family's details, guardians and children.";
    }

    @Override
    public void refresh() {
        Household h = controller.loadHousehold();
        familyName.setText(h.getName());
        address.setText(h.getAddress() == null ? "" : h.getAddress());
        children.setItems(FXCollections.observableArrayList(h.getChildren()));
        guardians.setItems(FXCollections.observableArrayList(controller.loadGuardians()));
    }

    private void newChild() {
        children.getSelectionModel().clearSelection();
        childForm.clear();
        childForm.setLastName(familyName.getText());
    }

    private void saveChild() {
        Child selected = children.getSelectionModel().getSelectedItem();
        boolean ok = selected == null
                ? Ui.run(() -> controller.onAddChild(childForm.getForm(), consent.isSelected()), "Child registered.")
                : Ui.run(() -> controller.onUpdateChild(selected, childForm.getForm()), "Child updated.");
        if (ok) {
            consent.setSelected(false);
            Ui.run(this::refresh);
        }
    }

    private void addGuardian() {
        TextField first = new TextField();
        TextField last = new TextField(familyName.getText());
        TextField phone = new TextField();
        TextField email = new TextField();
        GridPane form = Ui.form();
        Ui.field(form, 0, "First name", first);
        Ui.field(form, 1, "Last name", last);
        Ui.field(form, 2, "Phone", phone);
        Ui.field(form, 3, "Email", email);
        new FormDialog("Add guardian", "They can create their own login later with "
                + "'Claim counter registration' using their last name and phone.", form,
                () -> controller.onAddGuardian(first.getText(), last.getText(), phone.getText(), email.getText()))
                .openAndThen(() -> Ui.run(this::refresh));
    }

    /** Parents cannot delete records; they send a Removal Request work request to the pastor. */
    private void requestChildRemoval() {
        Child c = children.getSelectionModel().getSelectedItem();
        if (c == null) {
            Ui.warn("Select a child first.");
            return;
        }
        Ui.prompt("Ask pastor to remove", "Why should " + c.getFullName() + " be removed?")
                .ifPresent(reason -> Ui.run(() -> controller.onRequestChildRemoval(c, reason),
                        "Request sent. The pastor will review it; history is always kept."));
    }

    private void requestGuardianRemoval() {
        Person p = guardians.getSelectionModel().getSelectedItem();
        if (p == null) {
            Ui.warn("Select a guardian first.");
            return;
        }
        Ui.prompt("Ask pastor to remove", "Why should " + p.getFullName() + " be removed?")
                .ifPresent(reason -> Ui.run(() -> controller.onRequestGuardianRemoval(p, reason),
                        "Request sent to the pastor."));
    }
}
