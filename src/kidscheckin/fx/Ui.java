package kidscheckin.fx;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import javafx.util.StringConverter;
import kidscheckin.dao.DataAccessException;
import kidscheckin.model.ReportTable;
import kidscheckin.model.workrequest.WorkRequest;
import kidscheckin.service.BusinessRuleException;

/** Shared building blocks so every screen looks and behaves the same. */
final class Ui {

    static final String CSS = Ui.class.getResource("app.css").toExternalForm();
    private static Window owner;
    private static String themeClass = "theme-church";

    private Ui() { }

    static void setOwner(Window window) {
        owner = window;
    }

    static void setTheme(String styleClass) {
        themeClass = styleClass;
    }

    // ------------------------------------------------------------ dialogs

    static void info(String message) {
        alert(Alert.AlertType.INFORMATION, "Done", message);
    }

    static void warn(String message) {
        alert(Alert.AlertType.WARNING, "Cannot continue", message);
    }

    static boolean confirm(String message) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.OK, ButtonType.CANCEL);
        a.setHeaderText(null);
        a.setTitle("Please confirm");
        style(a);
        return a.showAndWait().filter(b -> b == ButtonType.OK).isPresent();
    }

    /** Text prompt. Empty Optional means the user cancelled. */
    static Optional<String> prompt(String title, String question) {
        TextInputDialog d = new TextInputDialog();
        d.setTitle(title);
        d.setHeaderText(null);
        d.setContentText(question);
        style(d);
        return d.showAndWait();
    }

    /** Business rule problems are warnings; database problems are errors with the cause. */
    static void error(RuntimeException e) {
        if (e instanceof BusinessRuleException) {
            warn(e.getMessage());
        } else if (e instanceof DataAccessException) {
            String detail = e.getCause() != null ? "\n\nDetail: " + e.getCause().getMessage() : "";
            alert(Alert.AlertType.ERROR, "Database error", e.getMessage() + detail);
            e.printStackTrace();
        } else {
            alert(Alert.AlertType.ERROR, "Unexpected error", String.valueOf(e.getMessage()));
            e.printStackTrace();
        }
    }

    /** Runs an action, turning any exception into a dialog. Returns true if it succeeded. */
    static boolean run(Runnable action) {
        try {
            action.run();
            return true;
        } catch (RuntimeException e) {
            error(e);
            return false;
        }
    }

    static boolean run(Runnable action, String success) {
        boolean ok = run(action);
        if (ok && success != null) {
            info(success);
        }
        return ok;
    }

    static void style(Dialog<?> dialog) {
        if (owner != null) {
            dialog.initOwner(owner);
        }
        dialog.getDialogPane().getStylesheets().add(CSS);
        dialog.getDialogPane().getStyleClass().add(themeClass);
    }

    private static void alert(Alert.AlertType type, String title, String message) {
        Alert a = new Alert(type);
        a.setTitle(title);
        a.setHeaderText(null);
        a.setContentText(message);
        style(a);
        a.showAndWait();
    }

    // ------------------------------------------------------------ controls

    static Button primary(String text, Runnable action) {
        return button(text, "primary", action);
    }

    static Button secondary(String text, Runnable action) {
        return button(text, "secondary", action);
    }

    static Button danger(String text, Runnable action) {
        return button(text, "danger", action);
    }

    private static Button button(String text, String styleClass, Runnable action) {
        Button b = new Button(text);
        b.getStyleClass().add(styleClass);
        b.setOnAction(e -> action.run());
        return b;
    }

    static Label label(String text, String styleClass) {
        Label l = new Label(text);
        l.getStyleClass().add(styleClass);
        l.setWrapText(true);
        return l;
    }

    static Label banner(String text, String kind) {
        Label l = label(text, "banner");
        l.getStyleClass().add("banner-" + kind);
        l.setMaxWidth(Double.MAX_VALUE);
        return l;
    }

    /** White rounded panel with a title and optional hint. */
    static VBox card(String title, String hint, Node... content) {
        VBox box = new VBox();
        box.getStyleClass().add("card");
        if (title != null) {
            box.getChildren().add(label(title, "card-title"));
        }
        if (hint != null) {
            box.getChildren().add(label(hint, "card-hint"));
        }
        box.getChildren().addAll(content);
        return box;
    }

    static HBox row(Node... nodes) {
        HBox h = new HBox(10, nodes);
        h.setFillHeight(false);
        return h;
    }

    static Region spacer() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        VBox.setVgrow(r, Priority.ALWAYS);
        return r;
    }

    static VBox grow(VBox box) {
        VBox.setVgrow(box, Priority.ALWAYS);
        return box;
    }

    /** Two-column label/field form. */
    static GridPane form() {
        GridPane g = new GridPane();
        g.setHgap(12);
        g.setVgap(10);
        ColumnConstraints labels = new ColumnConstraints();
        labels.setMinWidth(150);
        ColumnConstraints fields = new ColumnConstraints();
        fields.setHgrow(Priority.ALWAYS);
        g.getColumnConstraints().addAll(labels, fields);
        return g;
    }

    static void field(GridPane form, int row, String label, Node field) {
        form.add(label(label, "field-label"), 0, row);
        form.add(field, 1, row);
        if (field instanceof Region) {
            ((Region) field).setMaxWidth(Double.MAX_VALUE);
        }
    }

    // ------------------------------------------------------------ dates

    private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_LOCAL_DATE;

    /** DatePicker that shows and accepts YYYY-MM-DD. */
    static DatePicker datePicker() {
        DatePicker p = new DatePicker();
        p.setPromptText("YYYY-MM-DD");
        p.setConverter(new StringConverter<LocalDate>() {
            @Override
            public String toString(LocalDate d) {
                return d == null ? "" : ISO.format(d);
            }

            @Override
            public LocalDate fromString(String s) {
                if (s == null || s.isBlank()) {
                    return null;
                }
                try {
                    return LocalDate.parse(s.trim(), ISO);
                } catch (DateTimeParseException e) {
                    return null;
                }
            }
        });
        return p;
    }

    /**
     * Reads a DatePicker including text typed but not yet committed (a DatePicker only
     * commits on Enter or focus loss, so a button click could otherwise miss it).
     */
    static LocalDate dateOf(DatePicker p, String label) {
        String text = p.getEditor().getText();
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            LocalDate d = LocalDate.parse(text.trim(), ISO);
            p.setValue(d);
            return d;
        } catch (DateTimeParseException e) {
            throw new BusinessRuleException(label + " must be a date in the format YYYY-MM-DD.");
        }
    }

    // ------------------------------------------------------------ tables

    static TableView<Object[]> reportTable() {
        TableView<Object[]> t = new TableView<>();
        t.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        t.setPlaceholder(label("No rows to show", "muted"));
        return t;
    }

    /** Fills a table from any ReportTable; a "Status" column is drawn as colored badges. */
    static void fill(TableView<Object[]> table, ReportTable data) {
        table.getColumns().clear();
        String[] cols = data.getColumns();
        for (int i = 0; i < cols.length; i++) {
            final int index = i;
            TableColumn<Object[], String> c = new TableColumn<>(cols[i]);
            c.setCellValueFactory(cd -> new ReadOnlyStringWrapper(
                    cd.getValue()[index] == null ? "" : String.valueOf(cd.getValue()[index])));
            if ("Status".equals(cols[i])) {
                c.setCellFactory(col -> badgeCell());
            }
            table.getColumns().add(c);
        }
        table.setItems(FXCollections.observableArrayList(data.getRows()));
    }

    /** Work request queue table: works for every WorkRequest subclass (polymorphic getSummary). */
    static TableView<WorkRequest> workRequestTable() {
        TableView<WorkRequest> t = new TableView<>();
        t.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        t.setPlaceholder(label("Nothing in this queue", "muted"));
        t.getColumns().add(col("#", r -> String.valueOf(r.getRequestId()), 50));
        t.getColumns().add(col("Type", r -> r.getType().toString(), 140));
        TableColumn<WorkRequest, String> status = col("Status", r -> r.getStatus().toString(), 110);
        status.setCellFactory(c -> badgeCell());
        t.getColumns().add(status);
        t.getColumns().add(col("From", WorkRequest::getSenderName, 130));
        t.getColumns().add(col("About", WorkRequest::getSubjectName, 130));
        t.getColumns().add(col("Assigned to", r -> r.getAssignedName() == null ? "-" : r.getAssignedName(), 120));
        t.getColumns().add(col("Created", r -> r.getCreatedAt() == null ? "" : r.getCreatedAt().toLocalDate().toString(), 100));
        t.getColumns().add(col("Summary", WorkRequest::getSummary, 300));
        return t;
    }

    static void setRequests(TableView<WorkRequest> table, List<? extends WorkRequest> list) {
        table.setItems(FXCollections.observableArrayList(list));
    }

    private static TableColumn<WorkRequest, String> col(String title,
            java.util.function.Function<WorkRequest, String> value, double width) {
        TableColumn<WorkRequest, String> c = new TableColumn<>(title);
        c.setCellValueFactory(cd -> new ReadOnlyStringWrapper(value.apply(cd.getValue())));
        c.setPrefWidth(width);
        return c;
    }

    static <S> TableCell<S, String> badgeCell() {
        return new TableCell<S, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                setGraphic(empty || item == null || item.isEmpty() ? null : badge(item));
            }
        };
    }

    /** Colored pill for a status value. */
    static Label badge(String status) {
        Label l = new Label(status);
        l.getStyleClass().addAll("badge", "badge-" + badgeColor(status));
        return l;
    }

    private static String badgeColor(String s) {
        switch (s) {
            case "Accepted": case "Approved": case "Released": case "Disclosed": case "Completed":
            case "Checked Out": case "Active": case "Clear": case "Passed": case "Authorized":
                return "green";
            case "Checked In": case "Open": case "Assigned": case "Confirmed": case "Scheduled":
                return "blue";
            case "Submitted": case "Pending":
                return "amber";
            case "Declined": case "Rejected": case "Cancelled": case "Record found": case "Not passed":
            case "Inactive": case "Void": case "DO NOT RELEASE":
                return "red";
            default:
                return "gray";
        }
    }
}
