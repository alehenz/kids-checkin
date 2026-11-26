package kidscheckin.ui;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import kidscheckin.controller.CheckInController;
import kidscheckin.model.Child;
import kidscheckin.model.Household;
import kidscheckin.model.Room;
import kidscheckin.service.CheckInResult;

/** Use case: Check in child. View only: no SQL and no business rules here. */
public class CheckInPanel extends JPanel {

    private final CheckInController controller;
    private final JTextField searchField = new JTextField(24);
    private final DefaultListModel<Household> householdModel = new DefaultListModel<>();
    private final JList<Household> householdList = new JList<>(householdModel);
    private final DefaultListModel<Child> childModel = new DefaultListModel<>();
    private final JList<Child> childList = new JList<>(childModel);
    private final JTextArea careArea = new JTextArea(6, 30);

    public CheckInPanel(CheckInController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel top = new JPanel();
        top.add(new JLabel("Search any family member's name:"));
        top.add(searchField);
        JButton searchButton = new JButton("Search");
        top.add(searchButton);
        JButton registerButton = new JButton("Register new family");
        registerButton.addActionListener(e -> openCounterRegistration());
        top.add(registerButton);
        searchButton.addActionListener(e -> doSearch());
        searchField.addActionListener(e -> doSearch());
        add(top, BorderLayout.NORTH);

        householdList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        householdList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showChildren();
            }
        });
        childList.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        childList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showCareAlerts();
            }
        });

        JPanel lists = new JPanel(new GridLayout(1, 2, 8, 8));
        lists.add(titled(new JScrollPane(householdList), "Families"));
        lists.add(titled(new JScrollPane(childList), "Children attending today (Ctrl+click for several)"));
        add(lists, BorderLayout.CENTER);

        careArea.setEditable(false);
        careArea.setLineWrap(true);
        careArea.setWrapStyleWord(true);
        JPanel bottom = new JPanel(new BorderLayout(8, 8));
        bottom.add(titled(new JScrollPane(careArea), "Care alerts: confirm with the parent"), BorderLayout.CENTER);
        JButton checkInButton = new JButton("Check in selected children");
        checkInButton.addActionListener(e -> doCheckIn());
        JButton reprintButton = new JButton("Reprint tags");
        reprintButton.addActionListener(e -> doReprint());
        JPanel actions = new JPanel(new GridLayout(2, 1, 4, 4));
        actions.add(checkInButton);
        actions.add(reprintButton);
        bottom.add(actions, BorderLayout.EAST);
        add(bottom, BorderLayout.SOUTH);
    }

    private JPanel titled(java.awt.Component comp, String title) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(BorderFactory.createTitledBorder(title));
        p.add(comp, BorderLayout.CENTER);
        return p;
    }

    private void doSearch() {
        try {
            List<Household> results = controller.onSearch(searchField.getText());
            householdModel.clear();
            childModel.clear();
            careArea.setText("");
            results.forEach(householdModel::addElement);
            if (results.isEmpty()) {
                int choice = JOptionPane.showConfirmDialog(this, "No family found. Confirm with the parent "
                        + "they have not registered before.\n\nRegister them now?", "Family not found",
                        JOptionPane.YES_NO_OPTION);
                if (choice == JOptionPane.YES_OPTION) {
                    openCounterRegistration();
                }
            } else if (results.size() == 1) {
                householdList.setSelectedIndex(0);
            }
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        }
    }

    /** Alternate flow 1a: register at the counter, then return to step 3 (select children). */
    private void openCounterRegistration() {
        CounterRegistrationDialog dialog = new CounterRegistrationDialog(
                SwingUtilities.getWindowAncestor(this), controller);
        dialog.setVisible(true);
        Household created = dialog.getCreatedHousehold();
        if (created != null) {
            householdModel.clear();
            householdModel.addElement(created);
            householdList.setSelectedIndex(0);
            childList.setSelectionInterval(0, childModel.size() - 1);
        }
    }

    private void showChildren() {
        childModel.clear();
        careArea.setText("");
        Household h = householdList.getSelectedValue();
        if (h != null) {
            h.getChildren().forEach(childModel::addElement);
        }
    }

    /** Volunteers see full care details on screen; the printed tag only shows a flag. */
    private void showCareAlerts() {
        StringBuilder sb = new StringBuilder();
        for (Child c : childList.getSelectedValuesList()) {
            sb.append(c.getFullName()).append(" (age ").append(c.getAgeOn(LocalDate.now())).append(")\n");
            sb.append("  Allergies: ").append(c.hasAllergies() ? c.getAllergies() : "none listed").append('\n');
            if (c.getDisability() != null && !c.getDisability().isBlank()) {
                sb.append("  Needs: ").append(c.getDisability()).append('\n');
            }
            if (c.getCareNotes() != null && !c.getCareNotes().isBlank()) {
                sb.append("  Care notes: ").append(c.getCareNotes()).append('\n');
            }
        }
        careArea.setText(sb.toString());
        careArea.setCaretPosition(0);
    }

    /** Alternate flow 6a. The parent must be present: a reprinted parent tag can release children. */
    private void doReprint() {
        Household h = householdList.getSelectedValue();
        if (h == null) {
            JOptionPane.showMessageDialog(this, "Select the family first.");
            return;
        }
        int ok = JOptionPane.showConfirmDialog(this, "Reprint all tags for " + h.getName() + "?\n\n"
                + "Only reprint with the parent standing at the counter, and discard any partly printed tags.",
                "Reprint tags", JOptionPane.OK_CANCEL_OPTION);
        if (ok != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            int count = controller.onReprint(h);
            JOptionPane.showMessageDialog(this, "Reprinted " + count + " child tag(s) and the parent tag (see console).");
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        }
    }

    private void doCheckIn() {
        try {
            CheckInResult result = controller.onCheckIn(householdList.getSelectedValue(),
                    childList.getSelectedValuesList());
            StringBuilder sb = new StringBuilder("Checked in. Tags printed (see console).\n\n");
            for (Map.Entry<Child, Room> e : result.getAssignments().entrySet()) {
                sb.append(e.getKey().getFullName()).append("  ->  ").append(e.getValue().getName()).append('\n');
            }
            sb.append("\nPickup code: ").append(result.getCode().getCode());
            JOptionPane.showMessageDialog(this, sb.toString(), "Check-in complete",
                    JOptionPane.INFORMATION_MESSAGE);
            childList.clearSelection();
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        }
    }
}
