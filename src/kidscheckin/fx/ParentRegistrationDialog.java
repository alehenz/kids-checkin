package kidscheckin.fx;

import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import kidscheckin.controller.RegistrationController;

/** Use case: Register account (parent, at home). Children are added after signing in. */
class ParentRegistrationDialog {

    private final RegistrationController controller;

    ParentRegistrationDialog(RegistrationController controller) {
        this.controller = controller;
    }

    void open() {
        TextField family = new TextField();
        TextField address = new TextField();
        TextField first = new TextField();
        TextField last = new TextField();
        TextField email = new TextField();
        TextField phone = new TextField();
        TextField username = new TextField();
        PasswordField password = new PasswordField();
        PasswordField confirm = new PasswordField();
        GridPane form = Ui.form();
        Ui.field(form, 0, "Family name", family);
        Ui.field(form, 1, "Address", address);
        Ui.field(form, 2, "Your first name", first);
        Ui.field(form, 3, "Your last name", last);
        Ui.field(form, 4, "Email", email);
        Ui.field(form, 5, "Phone", phone);
        Ui.field(form, 6, "Username", username);
        Ui.field(form, 7, "Password (8+ characters)", password);
        Ui.field(form, 8, "Confirm password", confirm);
        boolean saved = new FormDialog("Create parent account",
                "After signing in, add your children under Family & children.", form,
                () -> controller.onRegisterParent(family.getText(), address.getText(), first.getText(),
                        last.getText(), email.getText(), phone.getText(), username.getText(),
                        password.getText().toCharArray(), confirm.getText().toCharArray())).open();
        if (saved) {
            Ui.info("Account created. You can sign in now.");
        }
    }
}
