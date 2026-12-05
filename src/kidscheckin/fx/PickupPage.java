package kidscheckin.fx;

import java.util.List;
import javafx.scene.control.CheckBox;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import kidscheckin.controller.FamilyController;
import kidscheckin.model.AuthorizedPickup;
import kidscheckin.model.ReportTable;

/** Parent use case: Manage pickup list, including the do-not-release list. */
class PickupPage extends VBox implements Page {

    private final FamilyController controller;
    private final TableView<Object[]> table = Ui.reportTable();
    private List<AuthorizedPickup> current = List.of();
    private final TextField name = new TextField();
    private final TextField relationship = new TextField();
    private final TextField phone = new TextField();
    private final CheckBox restricted = new CheckBox("Do NOT release my children to this person");

    PickupPage(FamilyController controller) {
        this.controller = controller;
        getStyleClass().add("page");
        table.setPrefHeight(260);
        VBox listCard = Ui.grow(Ui.card("People on file", "Guardians can always pick up. Volunteers check photo ID "
                + "against this list when a parent has no code.", table,
                Ui.row(Ui.danger("Remove selected", this::remove))));

        GridPane form = Ui.form();
        name.setPromptText("As it appears on their photo ID");
        Ui.field(form, 0, "Full name", name);
        Ui.field(form, 1, "Relationship", relationship);
        Ui.field(form, 2, "Phone", phone);
        Ui.field(form, 3, "", restricted);
        VBox addCard = Ui.card("Add a person", null, form, Ui.row(Ui.primary("Add", this::add)));
        getChildren().addAll(listCard, addCard);
    }

    @Override
    public String getTitle() {
        return "Pickup list";
    }

    @Override
    public String getSubtitle() {
        return "Who may, and who may not, pick up your children.";
    }

    @Override
    public void refresh() {
        current = controller.loadPickups();
        ReportTable t = new ReportTable("Name", "Relationship", "Phone", "Status");
        for (AuthorizedPickup p : current) {
            t.addRow(p.getFullName(), p.getRelationship(), p.getPhone(),
                    p.isRestricted() ? "DO NOT RELEASE" : "Authorized");
        }
        Ui.fill(table, t);
    }

    private void add() {
        if (Ui.run(() -> controller.onAddPickup(name.getText(), relationship.getText(), phone.getText(),
                restricted.isSelected()))) {
            name.clear();
            relationship.clear();
            phone.clear();
            restricted.setSelected(false);
            Ui.run(this::refresh);
        }
    }

    private void remove() {
        int row = table.getSelectionModel().getSelectedIndex();
        if (row < 0) {
            Ui.warn("Select a row first.");
            return;
        }
        if (Ui.confirm("Remove " + current.get(row).getFullName() + " from your list?")) {
            Ui.run(() -> controller.onRemovePickup(current.get(row)));
            Ui.run(this::refresh);
        }
    }
}
