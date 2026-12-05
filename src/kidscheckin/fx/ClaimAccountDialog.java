package kidscheckin.fx;

import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import kidscheckin.controller.RegistrationController;

/** A guardian registered at the counter (or added by a spouse) creates their own login. */
class ClaimAccountDialog {

    private final RegistrationController controller;

    ClaimAccountDialog(RegistrationController controller) {
        this.controller = controller;
    }

    void open() {
        TextField last = new TextField();
        TextField phone = new TextField();
        TextField username = new TextField();
        PasswordField password = new PasswordField();
        PasswordField confirm = new PasswordField();
        GridPane form = Ui.form();
        Ui.field(form, 0, "Last name", last);
        Ui.field(form, 1, "Phone", phone);
        Ui.field(form, 2, "Choose username", username);
        Ui.field(form, 3, "Password (8+ characters)", password);
        Ui.field(form, 4, "Confirm password", confirm);
        boolean saved = new FormDialog("Claim counter registration",
                "Use the last name and phone given at the check-in counter.", form,
                () -> controller.onClaimAccount(last.getText(), phone.getText(), username.getText(),
                        password.getText().toCharArray(), confirm.getText().toCharArray())).open();
        if (saved) {
            Ui.info("Login created. You can sign in now.");
        }
    }
}
