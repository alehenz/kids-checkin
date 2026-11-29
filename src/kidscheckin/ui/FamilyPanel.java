package kidscheckin.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import kidscheckin.controller.FamilyController;
import kidscheckin.model.Child;
import kidscheckin.model.Household;
import kidscheckin.model.Person;

/** Parent use cases: Update profiles, Register child, add a second guardian. */
public class FamilyPanel extends JPanel implements Refreshable {

    private final FamilyController controller;
    private final JTextField familyName = new JTextField(20);
    private final JTextField address = new JTextField(28);
    private final DefaultListModel<Person> guardians = new DefaultListModel<>();
    private final JList<Person> guardianList = new JList<>(guardians);
    private final DefaultListModel<Child> children = new DefaultListModel<>();
    private final JList<Child> childList = new JList<>(children);
    private final ChildFormPanel childForm = new ChildFormPanel();
    private final JCheckBox consent = new JCheckBox("I consent to storing my child's care information");

    public FamilyPanel(FamilyController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        Forms.Grid householdForm = new Forms.Grid();
        householdForm.row("Family name", familyName).row("Address", address);
        JButton saveHousehold = new JButton("Save family details");
        saveHousehold.addActionListener(e -> run(() -> controller.onSaveHousehold(familyName.getText(), address.getText()),
                "Family details saved."));
        householdForm.full(saveHousehold);

        JButton addGuardian = new JButton("Add guardian (e.g. spouse)");
        addGuardian.addActionListener(e -> addGuardian());
        JButton removeGuardian = new JButton("Ask pastor to remove");
        removeGuardian.addActionListener(e -> requestGuardianRemoval());
        JPanel guardianButtons = new JPanel(new GridLayout(1, 2, 4, 4));
        guardianButtons.add(addGuardian);
        guardianButtons.add(removeGuardian);
        JPanel guardianPanel = new JPanel(new BorderLayout());
        guardianPanel.add(new JScrollPane(guardianList), BorderLayout.CENTER);
        guardianPanel.add(guardianButtons, BorderLayout.SOUTH);

        JPanel top = new JPanel(new GridLayout(1, 2, 8, 8));
        top.add(Forms.titled(householdForm, "Family"));
        top.add(Forms.titled(guardianPanel, "Guardians"));
        add(top, BorderLayout.NORTH);

        childList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        childList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && childList.getSelectedValue() != null) {
                childForm.setChild(childList.getSelectedValue());
            }
        });
        JButton newChild = new JButton("New child");
        newChild.addActionListener(e -> {
            childList.clearSelection();
            childForm.clear();
            childForm.setLastName(familyName.getText());
        });
        JButton removeChild = new JButton("Ask pastor to remove");
        removeChild.addActionListener(e -> requestChildRemoval());
        JPanel childButtons = new JPanel(new GridLayout(2, 1, 4, 4));
        childButtons.add(newChild);
        childButtons.add(removeChild);
        JPanel listPanel = new JPanel(new BorderLayout());
        listPanel.add(new JScrollPane(childList), BorderLayout.CENTER);
        listPanel.add(childButtons, BorderLayout.SOUTH);

        JButton saveChild = new JButton("Save child");
        saveChild.addActionListener(e -> saveChild());
        JPanel formPanel = new JPanel(new BorderLayout());
        formPanel.add(childForm, BorderLayout.CENTER);
        JPanel formButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        formButtons.add(consent);
        formButtons.add(saveChild);
        formPanel.add(formButtons, BorderLayout.SOUTH);

        JPanel center = new JPanel(new BorderLayout(8, 8));
        center.add(Forms.titled(listPanel, "Children"), BorderLayout.WEST);
        center.add(Forms.titled(formPanel, "Child details"), BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);
    }

    @Override
    public void refresh() {
        try {
            Household h = controller.loadHousehold();
            familyName.setText(h.getName());
            address.setText(h.getAddress() == null ? "" : h.getAddress());
            children.clear();
            h.getChildren().forEach(children::addElement);
            guardians.clear();
            controller.loadGuardians().forEach(guardians::addElement);
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        }
    }

    private void saveChild() {
        Child selected = childList.getSelectedValue();
        if (selected == null) {
            run(() -> controller.onAddChild(childForm.getForm(), consent.isSelected()), "Child registered.");
        } else {
            run(() -> controller.onUpdateChild(selected, childForm.getForm()), "Child updated.");
        }
        consent.setSelected(false);
    }

    /** Parents cannot delete records; they send a Removal Request work request to the pastor. */
    private void requestChildRemoval() {
        Child c = childList.getSelectedValue();
        if (c == null) {
            JOptionPane.showMessageDialog(this, "Select a child first.");
            return;
        }
        String reason = JOptionPane.showInputDialog(this, "Why should " + c.getFullName()
                + " be removed? (for example: moved to another church)");
        if (reason != null) {
            run(() -> controller.onRequestChildRemoval(c, reason),
                    "Request sent. The pastor will review it; history is always kept.");
        }
    }

    private void requestGuardianRemoval() {
        Person p = guardianList.getSelectedValue();
        if (p == null) {
            JOptionPane.showMessageDialog(this, "Select a guardian first.");
            return;
        }
        String reason = JOptionPane.showInputDialog(this, "Why should " + p.getFullName() + " be removed?");
        if (reason != null) {
            run(() -> controller.onRequestGuardianRemoval(p, reason), "Request sent to the pastor.");
        }
    }

    private void addGuardian() {
        JTextField first = new JTextField(16);
        JTextField last = new JTextField(familyName.getText(), 16);
        JTextField phone = new JTextField(16);
        JTextField email = new JTextField(16);
        Forms.Grid form = new Forms.Grid();
        form.row("First name", first).row("Last name", last).row("Phone", phone).row("Email", email);
        if (JOptionPane.showConfirmDialog(this, form, "Add guardian", JOptionPane.OK_CANCEL_OPTION)
                == JOptionPane.OK_OPTION) {
            run(() -> controller.onAddGuardian(first.getText(), last.getText(), phone.getText(), email.getText()),
                    "Guardian added. They can create their own login with 'Claim counter registration' "
                    + "using their last name and phone.");
        }
    }

    private void run(Runnable action, String successMessage) {
        try {
            action.run();
            JOptionPane.showMessageDialog(this, successMessage);
            refresh();
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        }
    }
}
