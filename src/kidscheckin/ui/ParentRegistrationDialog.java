package kidscheckin.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import kidscheckin.controller.RegistrationController;

/** Use case: Register account (parent, at home). Children are added after logging in. */
public class ParentRegistrationDialog extends JDialog {

    private final JTextField familyName = new JTextField(20);
    private final JTextField address = new JTextField(20);
    private final JTextField first = new JTextField(20);
    private final JTextField last = new JTextField(20);
    private final JTextField email = new JTextField(20);
    private final JTextField phone = new JTextField(20);
    private final JTextField username = new JTextField(20);
    private final JPasswordField password = new JPasswordField(20);
    private final JPasswordField confirm = new JPasswordField(20);

    public ParentRegistrationDialog(JFrame owner, RegistrationController controller) {
        super(owner, "Create parent account", true);
        Forms.Grid form = new Forms.Grid();
        form.row("Family name", familyName).row("Address", address)
            .row("Your first name", first).row("Your last name", last)
            .row("Email", email).row("Phone", phone)
            .row("Username", username).row("Password (8+ characters)", password).row("Confirm password", confirm)
            .full(new JLabel("After logging in, add your children under My family."));

        JButton save = new JButton("Create account");
        save.addActionListener(e -> {
            try {
                controller.onRegisterParent(familyName.getText(), address.getText(), first.getText(),
                        last.getText(), email.getText(), phone.getText(), username.getText(),
                        password.getPassword(), confirm.getPassword());
                JOptionPane.showMessageDialog(this, "Account created. You can log in now.");
                dispose();
            } catch (RuntimeException ex) {
                UiErrors.show(this, ex);
            }
        });
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(save);
        getContentPane().add(form, BorderLayout.CENTER);
        getContentPane().add(buttons, BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(owner);
    }
}
