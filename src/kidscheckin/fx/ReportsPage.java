package kidscheckin.fx;

import javafx.collections.FXCollections;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.layout.VBox;
import kidscheckin.controller.AdminController;
import kidscheckin.model.ReportTable;
import kidscheckin.model.Service;
import kidscheckin.service.ReportService;

/** Admin use case: Run reports. Read-only. */
class ReportsPage extends VBox implements Page {

    private final AdminController controller;
    private final ComboBox<Service> service = new ComboBox<>();
    private final ComboBox<String> report = new ComboBox<>(FXCollections.observableArrayList(ReportService.REPORTS));
    private final TableView<Object[]> table = Ui.reportTable();
    private final Label count = Ui.label("", "muted");

    ReportsPage(AdminController controller) {
        this.controller = controller;
        getStyleClass().add("page");
        report.setValue(ReportService.REPORTS[0]);
        table.setPrefHeight(420);
        VBox pick = Ui.card(null, null, Ui.row(Ui.label("Service", "field-label"), service,
                Ui.label("Report", "field-label"), report, Ui.primary("Run report", this::run), count));
        getChildren().addAll(pick, Ui.grow(Ui.card(null, null, table)));
    }

    @Override
    public String getTitle() {
        return "Reports";
    }

    @Override
    public String getSubtitle() {
        return "Attendance, incidents, overrides, first-time children and volunteers on duty.";
    }

    @Override
    public void refresh() {
        service.setItems(FXCollections.observableArrayList(controller.loadReportServices()));
        if (!service.getItems().isEmpty() && service.getValue() == null) {
            service.setValue(service.getItems().get(service.getItems().size() - 1));
        }
    }

    private void run() {
        Ui.run(() -> {
            ReportTable t = controller.onRunReport(service.getValue(), report.getValue());
            Ui.fill(table, t);
            count.setText(t.isEmpty() ? "No rows." : t.getRows().size() + " row(s)");
        });
    }
}
