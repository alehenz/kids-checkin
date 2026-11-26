package kidscheckin.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import kidscheckin.controller.CheckInController;
import kidscheckin.model.ChildForm;
import kidscheckin.model.Household;

/** Alternate flow 1a: Register family at counter. Minimum safety data only. */
public class CounterRegistrationDialog extends JDialog {

    private final CheckInController controller;
    private final JTextField familyName = new JTextField(18);
    private final JTextField guardianFirst = new JTextField(18);
    private final JTextField guardianLast = new JTextField(18);
    private final JTextField phone = new JTextField(18);
    private final JTextField email = new JTextField(18);
    private final ChildFormPanel childForm = new ChildFormPanel();
    private final List<ChildForm> children = new ArrayList<>();
    private final DefaultListModel<String> childNames = new DefaultListModel<>();
    private final JCheckBox consent = new JCheckBox(
            "Parent consents to storing this care information (entered by me on their behalf)");
    private Household created;

    public CounterRegistrationDialog(Window owner, CheckInController controller) {
        super(owner, "Register family at counter", ModalityType.APPLICATION_MODAL);
        this.controller = controller;

        Forms.Grid guardian = new Forms.Grid();
        guardian.row("Family name", familyName).row("Guardian first name", guardianFirst)
                .row("Guardian last name", guardianLast).row("Phone", phone).row("Email (optional)", email);
        guardianLast.addActionListener(e -> familyName.setText(guardianLast.getText()));

        JButton addChild = new JButton("Add child to list");
        addChild.addActionListener(e -> addChild());
        JPanel childSide = new JPanel(new BorderLayout());
        childSide.add(childForm, BorderLayout.CENTER);
        JPanel addRow = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        addRow.add(addChild);
        childSide.add(addRow, BorderLayout.SOUTH);

        JPanel left = new JPanel(new BorderLayout());
        left.add(Forms.titled(guardian, "Guardian"), BorderLayout.NORTH);
        left.add(Forms.titled(new JScrollPane(new JList<>(childNames)), "Children to register"), BorderLayout.CENTER);

        JPanel center = new JPanel(new BorderLayout(8, 8));
        center.add(left, BorderLayout.WEST);
        center.add(Forms.titled(childSide, "Child"), BorderLayout.CENTER);

        JButton save = new JButton("Register and continue to check-in");
        save.addActionListener(e -> save());
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(consent, BorderLayout.CENTER);
        bottom.add(save, BorderLayout.EAST);
        bottom.add(new JLabel("  The parent can create a login later with 'Claim counter registration'."),
                BorderLayout.SOUTH);

        getContentPane().add(center, BorderLayout.CENTER);
        getContentPane().add(bottom, BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(owner);
    }

    private void addChild() {
        try {
            ChildForm f = childForm.getForm();
            if (f.firstName == null || f.firstName.isBlank() || f.dob == null) {
                throw new kidscheckin.service.BusinessRuleException("Child first name and date of birth are required.");
            }
            children.add(f);
            childNames.addElement(f.firstName + " " + f.lastName + "  (" + f.dob + ")");
            childForm.clear();
            childForm.setLastName(guardianLast.getText());
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        }
    }

    private void save() {
        try {
            created = controller.onRegisterAtCounter(familyName.getText(), guardianFirst.getText(),
                    guardianLast.getText(), phone.getText(), email.getText(), children, consent.isSelected());
            dispose();
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        }
    }

    /** Null if the volunteer closed the dialog without registering. */
    public Household getCreatedHousehold() {
        return created;
    }
}
