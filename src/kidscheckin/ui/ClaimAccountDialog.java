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

/** A guardian registered at the counter (or added by a spouse) creates their own login. */
public class ClaimAccountDialog extends JDialog {

    private final JTextField last = new JTextField(20);
    private final JTextField phone = new JTextField(20);
    private final JTextField username = new JTextField(20);
    private final JPasswordField password = new JPasswordField(20);
    private final JPasswordField confirm = new JPasswordField(20);

    public ClaimAccountDialog(JFrame owner, RegistrationController controller) {
        super(owner, "Claim counter registration", true);
        Forms.Grid form = new Forms.Grid();
        form.full(new JLabel("Use the last name and phone given at the check-in counter."))
            .row("Last name", last).row("Phone", phone)
            .row("Choose username", username).row("Password (8+ characters)", password)
            .row("Confirm password", confirm);
        JButton save = new JButton("Create login");
        save.addActionListener(e -> {
            try {
                controller.onClaimAccount(last.getText(), phone.getText(), username.getText(),
                        password.getPassword(), confirm.getPassword());
                JOptionPane.showMessageDialog(this, "Login created. You can log in now.");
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
