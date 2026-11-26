package kidscheckin.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import kidscheckin.AppContext;

public class LoginFrame extends JFrame {

    private final AppContext app;
    private final JTextField usernameField = new JTextField(18);
    private final JPasswordField passwordField = new JPasswordField(18);

    public LoginFrame(AppContext app) {
        super("Kids Check-In: Log in");
        this.app = app;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        Forms.Grid form = new Forms.Grid();
        form.row("Username", usernameField).row("Password", passwordField);

        JButton loginButton = new JButton("Log in");
        loginButton.addActionListener(e -> doLogin());
        passwordField.addActionListener(e -> doLogin()); // Enter key logs in

        JButton registerButton = new JButton("New parent account");
        registerButton.addActionListener(e -> new ParentRegistrationDialog(this, app.getRegistrationController()).setVisible(true));
        JButton claimButton = new JButton("Claim counter registration");
        claimButton.addActionListener(e -> new ClaimAccountDialog(this, app.getRegistrationController()).setVisible(true));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(registerButton);
        buttons.add(claimButton);
        buttons.add(loginButton);

        getContentPane().add(form, BorderLayout.CENTER);
        getContentPane().add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(loginButton);
        pack();
        setLocationRelativeTo(null);
    }

    private void doLogin() {
        try {
            app.getLoginController().login(usernameField.getText(), passwordField.getPassword());
            new MainFrame(app).setVisible(true);
            dispose();
        } catch (RuntimeException ex) {
            passwordField.setText("");
            UiErrors.show(this, ex);
        }
    }
}
