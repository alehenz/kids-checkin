package kidscheckin.fx;

import javafx.collections.FXCollections;
import javafx.scene.control.ListView;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import kidscheckin.controller.AdminController;
import kidscheckin.model.Person;
import kidscheckin.model.enums.ClearanceStatus;

/** Admin use cases: Register volunteer (new or existing adult) and deactivate. */
class VolunteersPage extends VBox implements Page {

    private final AdminController controller;
    private final ListView<Person> approved = new ListView<>();
    private final ListView<Person> searchResults = new ListView<>();

    VolunteersPage(AdminController controller) {
        this.controller = controller;
        getStyleClass().add("page");

        approved.setPrefHeight(220);
        VBox approvedCard = Ui.card("Approved volunteers", null, approved,
                Ui.row(Ui.danger("Deactivate selected", this::deactivate)));

        TextField first = new TextField();
        TextField last = new TextField();
        TextField email = new TextField();
        TextField phone = new TextField();
        TextField username = new TextField();
        PasswordField password = new PasswordField();
        PasswordField confirm = new PasswordField();
        GridPane form = Ui.form();
        Ui.field(form, 0, "First name", first);
        Ui.field(form, 1, "Last name", last);
        Ui.field(form, 2, "Email", email);
        Ui.field(form, 3, "Phone", phone);
        Ui.field(form, 4, "Username", username);
        Ui.field(form, 5, "Temporary password", password);
        Ui.field(form, 6, "Confirm password", confirm);
        VBox registerCard = Ui.card("Register a new volunteer", "They start as Pending and follow the "
                + "onboarding steps.", form, Ui.row(Ui.primary("Register", () -> {
                    if (Ui.run(() -> controller.onRegisterVolunteer(first.getText(), last.getText(), email.getText(),
                            phone.getText(), username.getText(), password.getText().toCharArray(),
                            confirm.getText().toCharArray()),
                            "Registered as Pending. Track progress in Volunteer onboarding.")) {
                        for (TextField f : new TextField[] {first, last, email, phone, username, password, confirm}) {
                            f.clear();
                        }
                    }
                })));

        TextField term = new TextField();
        term.setPromptText("Name of an existing adult, for example a parent");
        Runnable search = () -> Ui.run(() -> searchResults.setItems(
                FXCollections.observableArrayList(controller.onSearchAdults(term.getText()))));
        term.setOnAction(e -> search.run());
        searchResults.setPrefHeight(140);
        HBox.setHgrow(term, Priority.ALWAYS);
        VBox existingCard = Ui.card("Existing adult becomes a volunteer", "One person, one more role.",
                new HBox(10, term, Ui.secondary("Search", search)), searchResults,
                Ui.row(Ui.primary("Add as volunteer", () -> Ui.run(() ->
                        controller.onAddVolunteerRole(searchResults.getSelectionModel().getSelectedItem()),
                        "Volunteer role added as Pending."))));

        HBox forms = new HBox(16, registerCard, existingCard);
        HBox.setHgrow(registerCard, Priority.ALWAYS);
        HBox.setHgrow(existingCard, Priority.ALWAYS);
        getChildren().addAll(approvedCard, forms);
    }

    @Override
    public String getTitle() {
        return "Volunteers";
    }

    @Override
    public String getSubtitle() {
        return "Register volunteers and manage approved ones. Approval happens in Volunteer onboarding.";
    }

    @Override
    public void refresh() {
        approved.setItems(FXCollections.observableArrayList(controller.loadVolunteers(ClearanceStatus.APPROVED)));
    }

    private void deactivate() {
        Person p = approved.getSelectionModel().getSelectedItem();
        if (p == null) {
            Ui.warn("Select a volunteer.");
            return;
        }
        if (Ui.confirm("Deactivate " + p.getFullName() + " as a volunteer?") && Ui.run(() -> controller.onDeactivate(p))) {
            Ui.run(this::refresh);
        }
    }
}
