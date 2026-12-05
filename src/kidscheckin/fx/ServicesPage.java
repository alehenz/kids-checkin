package kidscheckin.fx;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import kidscheckin.controller.AdminController;
import kidscheckin.model.Service;
import kidscheckin.service.BusinessRuleException;

/** Admin use case: Schedule service, then open and close it. */
class ServicesPage extends VBox implements Page {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("EEE yyyy-MM-dd  HH:mm");

    private final AdminController controller;
    private final TableView<Service> table = new TableView<>();
    private final TextField name = new TextField("Sunday 11 AM");
    private final DatePicker date = Ui.datePicker();
    private final TextField time = new TextField("11:00");

    ServicesPage(AdminController controller) {
        this.controller = controller;
        getStyleClass().add("page");

        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPrefHeight(300);
        TableColumn<Service, String> n = new TableColumn<>("Service");
        n.setCellValueFactory(cd -> new ReadOnlyStringWrapper(cd.getValue().getName()));
        TableColumn<Service, String> when = new TableColumn<>("Starts");
        when.setCellValueFactory(cd -> new ReadOnlyStringWrapper(cd.getValue().getStart().format(FMT)));
        TableColumn<Service, String> status = new TableColumn<>("Status");
        status.setCellValueFactory(cd -> new ReadOnlyStringWrapper(cd.getValue().getStatus().toString()));
        status.setCellFactory(c -> Ui.badgeCell());
        table.getColumns().add(n);
        table.getColumns().add(when);
        table.getColumns().add(status);
        VBox listCard = Ui.card("Services", "Last 7 days and upcoming. Scheduled, then Open, then Closed.", table,
                Ui.row(Ui.primary("Open selected", () -> act(() -> controller.onOpen(selected()))),
                       Ui.secondary("Close selected", () -> act(() -> controller.onClose(selected())))));

        date.setValue(LocalDate.now());
        GridPane form = Ui.form();
        Ui.field(form, 0, "Name", name);
        Ui.field(form, 1, "Date", date);
        Ui.field(form, 2, "Start time (HH:MM)", time);
        VBox addCard = Ui.card("Schedule a service", null, form, Ui.row(Ui.primary("Schedule", () -> act(() -> {
            LocalDate d = Ui.dateOf(date, "Date");
            if (d == null) {
                throw new BusinessRuleException("Choose the date.");
            }
            LocalTime t;
            try {
                t = LocalTime.parse(time.getText().trim());
            } catch (DateTimeParseException e) {
                throw new BusinessRuleException("Start time must be HH:MM in 24-hour format, for example 09:30.");
            }
            controller.onSchedule(name.getText(), LocalDateTime.of(d, t));
        }))));
        addCard.setMaxWidth(620);
        getChildren().addAll(listCard, addCard);
    }

    @Override
    public String getTitle() {
        return "Services";
    }

    @Override
    public String getSubtitle() {
        return "Check-in is only possible for an Open service.";
    }

    @Override
    public void refresh() {
        table.setItems(FXCollections.observableArrayList(controller.loadServices()));
    }

    private Service selected() {
        return table.getSelectionModel().getSelectedItem();
    }

    private void act(Runnable action) {
        if (Ui.run(action)) {
            Ui.run(this::refresh);
        }
    }
}
