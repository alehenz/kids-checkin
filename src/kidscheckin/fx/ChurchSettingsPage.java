package kidscheckin.fx;

import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import kidscheckin.controller.OnboardingController;
import kidscheckin.model.Enterprise;

/** The church's police organization code, entered once by the pastor. */
class ChurchSettingsPage extends VBox implements Page {

    private final OnboardingController controller;
    private final Label church = Ui.label("", "card-title");
    private final TextField code = new TextField();

    ChurchSettingsPage(OnboardingController controller) {
        this.controller = controller;
        getStyleClass().add("page");
        GridPane form = Ui.form();
        Ui.field(form, 0, "Church", church);
        Ui.field(form, 1, "Police organization code", code);
        VBox card = Ui.card("Police records check", "Volunteers include this code automatically when they "
                + "submit a vulnerable sector check.", form,
                Ui.row(Ui.primary("Save", () -> {
                    if (Ui.run(() -> controller.onSaveChurchCode(code.getText()), "Organization code saved.")) {
                        Ui.run(this::refresh);
                    }
                })));
        card.setMaxWidth(620);
        getChildren().add(card);
    }

    @Override
    public String getTitle() {
        return "Church settings";
    }

    @Override
    public String getSubtitle() {
        return "Settings that connect the church with the police service.";
    }

    @Override
    public void refresh() {
        Enterprise e = controller.loadChurch();
        church.setText(e.getName());
        code.setText(e.getPoliceOrgCode() == null ? "" : e.getPoliceOrgCode());
    }
}
