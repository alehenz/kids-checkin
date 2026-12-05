package kidscheckin.fx;

import javafx.scene.control.TableView;
import javafx.scene.layout.VBox;
import kidscheckin.controller.FamilyController;

/** Parent use case: View check-in history. */
class HistoryPage extends VBox implements Page {

    private final FamilyController controller;
    private final TableView<Object[]> table = Ui.reportTable();

    HistoryPage(FamilyController controller) {
        this.controller = controller;
        getStyleClass().add("page");
        table.setPrefHeight(480);
        getChildren().add(Ui.grow(Ui.card("Attendance", null, table)));
    }

    @Override
    public String getTitle() {
        return "Check-in history";
    }

    @Override
    public String getSubtitle() {
        return "Every service your children attended, newest first.";
    }

    @Override
    public void refresh() {
        Ui.fill(table, controller.loadHistory());
    }
}
