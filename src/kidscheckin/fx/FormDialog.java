package kidscheckin.fx;

import javafx.event.ActionEvent;
import javafx.scene.Node;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.layout.VBox;
import kidscheckin.service.BusinessRuleException;

/**
 * A modal form whose OK button runs the save action. If saving fails (for example a
 * validation rule), the error is shown and the dialog STAYS OPEN with the user's input.
 */
class FormDialog extends Dialog<ButtonType> {

    private boolean saved;

    FormDialog(String title, String hint, Node content, Runnable save) {
        setTitle(title);
        setHeaderText(null);
        Ui.style(this);
        VBox body = new VBox(12);
        if (hint != null) {
            body.getChildren().add(Ui.label(hint, "card-hint"));
        }
        body.getChildren().add(content);
        body.setMinWidth(480);
        getDialogPane().setContent(body);
        getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        Node ok = getDialogPane().lookupButton(ButtonType.OK);
        ok.getStyleClass().add("primary");
        ok.addEventFilter(ActionEvent.ACTION, e -> {
            try {
                save.run();
                saved = true;
            } catch (BusinessRuleException ex) {
                Ui.error(ex);
                e.consume(); // keep the dialog open
            } catch (RuntimeException ex) {
                Ui.error(ex);
                e.consume();
            }
        });
    }

    /** Shows the dialog; returns true if the form was saved. */
    boolean open() {
        showAndWait();
        return saved;
    }

    void openAndThen(Runnable afterSave) {
        if (open()) {
            afterSave.run();
        }
    }
}
