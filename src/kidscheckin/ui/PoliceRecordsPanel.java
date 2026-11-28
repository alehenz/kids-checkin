package kidscheckin.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import kidscheckin.controller.PoliceController;
import kidscheckin.model.Person;
import kidscheckin.model.enums.CheckResult;
import kidscheckin.model.workrequest.WorkRequest;

/** Metro Police Service: Records Check Unit work queue. Buttons depend on clerk or supervisor role. */
public class PoliceRecordsPanel extends JPanel implements Refreshable {

    private final PoliceController controller;
    private final JTable table = new JTable();
    private List<WorkRequest> rows = new ArrayList<>();
    private final JCheckBox mineOnly = new JCheckBox("Only requests assigned to me");
    private final JCheckBox openOnly = new JCheckBox("Open only", true);
    private final JComboBox<Person> clerkBox = new JComboBox<>();

    public PoliceRecordsPanel(PoliceController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT));
        filters.add(new JLabel(controller.isSupervisor() ? "Role: Records Supervisor" : "Role: Records Clerk"));
        filters.add(openOnly);
        filters.add(mineOnly);
        JButton reload = new JButton("Refresh");
        filters.add(reload);
        reload.addActionListener(e -> refresh());
        openOnly.addActionListener(e -> refresh());
        mineOnly.addActionListener(e -> refresh());
        add(filters, BorderLayout.NORTH);
        add(Forms.titled(new JScrollPane(table), "Records Check Unit queue"), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        if (controller.isSupervisor()) {
            actions.add(clerkBox);
            JButton assign = new JButton("Assign to clerk");
            assign.addActionListener(e -> withSelected(r -> controller.onAssign(r, (Person) clerkBox.getSelectedItem())));
            actions.add(assign);
            JButton release = new JButton("Release result to applicant");
            release.addActionListener(e -> withSelected(controller::onRelease));
            actions.add(release);
        }
        if (controller.isClerk()) {
            JButton complete = new JButton("Complete check");
            complete.addActionListener(e -> withSelected(this::completeCheck));
            actions.add(complete);
        }
        JButton disclose = new JButton("Process disclosure to church");
        disclose.addActionListener(e -> withSelected(controller::onProcessDisclosure));
        actions.add(disclose);
        add(actions, BorderLayout.SOUTH);
    }

    @Override
    public void refresh() {
        try {
            if (controller.isSupervisor()) {
                clerkBox.setModel(new DefaultComboBoxModel<>(controller.loadClerks().toArray(new Person[0])));
            }
            rows = new ArrayList<>();
            for (WorkRequest r : controller.loadQueue()) {
                if (openOnly.isSelected() && !r.isOpen()) {
                    continue;
                }
                if (mineOnly.isSelected() && (r.getAssignedTo() == null || r.getAssignedTo() != controller.myId())) {
                    continue;
                }
                rows.add(r);
            }
            table.setModel(Forms.tableModel(Forms.workRequests(rows)));
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        }
    }

    private void completeCheck(WorkRequest r) {
        JComboBox<CheckResult> result = new JComboBox<>(CheckResult.values());
        JTextArea notes = new JTextArea(4, 30);
        JPanel p = new JPanel(new BorderLayout(4, 4));
        p.add(result, BorderLayout.NORTH);
        p.add(new JScrollPane(notes), BorderLayout.CENTER);
        if (JOptionPane.showConfirmDialog(this, p, "Complete check #" + r.getRequestId(),
                JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            controller.onComplete(r, (CheckResult) result.getSelectedItem(), notes.getText());
        }
    }

    private interface Action {
        void run(WorkRequest r);
    }

    private void withSelected(Action action) {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a request first.");
            return;
        }
        try {
            action.run(rows.get(row));
            refresh();
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        }
    }
}
