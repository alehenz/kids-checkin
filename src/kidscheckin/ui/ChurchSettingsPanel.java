package kidscheckin.ui;

import java.awt.BorderLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import kidscheckin.controller.OnboardingController;
import kidscheckin.model.Enterprise;

/** The church's police organization code, entered once by the pastor. */
public class ChurchSettingsPanel extends JPanel implements Refreshable {

    private final OnboardingController controller;
    private final JLabel churchName = new JLabel();
    private final JTextField code = new JTextField(16);

    public ChurchSettingsPanel(OnboardingController controller) {
        this.controller = controller;
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        Forms.Grid form = new Forms.Grid();
        form.row("Church", churchName).row("Police organization code", code)
            .full(new JLabel("Volunteers include this code automatically when they submit a police check."));
        JButton save = new JButton("Save");
        save.addActionListener(e -> {
            try {
                controller.onSaveChurchCode(code.getText());
                JOptionPane.showMessageDialog(this, "Organization code saved.");
                refresh();
            } catch (RuntimeException ex) {
                UiErrors.show(this, ex);
            }
        });
        form.full(save);
        add(form, BorderLayout.NORTH);
    }

    @Override
    public void refresh() {
        try {
            Enterprise church = controller.loadChurch();
            churchName.setText(church.getName());
            code.setText(church.getPoliceOrgCode() == null ? "" : church.getPoliceOrgCode());
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        }
    }
}
