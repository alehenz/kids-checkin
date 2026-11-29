package kidscheckin.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import kidscheckin.controller.AdminController;
import kidscheckin.controller.OnboardingController;
import kidscheckin.model.Person;
import kidscheckin.model.enums.ClearanceStatus;
import kidscheckin.model.enums.InterviewOutcome;
import kidscheckin.model.enums.WorkRequestStatus;
import kidscheckin.model.workrequest.OnboardingStatus;
import kidscheckin.model.workrequest.VolunteerApplicationRequest;
import kidscheckin.model.workrequest.WorkRequest;

/** The pastor's side: application queue, interview scheduling, and the gated approval. */
public class PastorOnboardingPanel extends JPanel implements Refreshable {

    private final OnboardingController controller;
    private final AdminController adminController;
    private final JTable queueTable = new JTable();
    private List<WorkRequest> queue = new ArrayList<>();
    private final DefaultListModel<Person> pending = new DefaultListModel<>();
    private final JList<Person> pendingList = new JList<>(pending);
    private final JTextArea statusArea = new JTextArea(10, 40);
    private final JTextField date = new JTextField(LocalDate.now().plusDays(3).toString(), 10);
    private final JTextField time = new JTextField("19:00", 6);
    private OnboardingStatus selectedStatus;

    public PastorOnboardingPanel(OnboardingController controller, AdminController adminController) {
        this.controller = controller;
        this.adminController = adminController;
        setLayout(new GridLayout(1, 2, 8, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        // Left: the Pastoral Office work queue
        JButton accept = new JButton("Accept");
        accept.addActionListener(e -> withApplication(app -> {
            String reply = JOptionPane.showInputDialog(this, "Message to the applicant (optional):");
            if (reply != null) {
                controller.onAccept(app, reply);
            }
        }));
        JButton decline = new JButton("Decline");
        decline.addActionListener(e -> withApplication(app -> {
            String reason = JOptionPane.showInputDialog(this, "Reason, shared with the applicant:");
            if (reason != null) {
                controller.onDecline(app, reason);
            }
        }));
        JPanel queueButtons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        queueButtons.add(accept);
        queueButtons.add(decline);
        JPanel left = new JPanel(new BorderLayout());
        left.add(new JScrollPane(queueTable), BorderLayout.CENTER);
        left.add(queueButtons, BorderLayout.SOUTH);
        add(Forms.titled(left, "Pastoral Office queue: volunteer applications"));

        // Right: pending volunteers and their onboarding status
        pendingList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        pendingList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showStatus();
            }
        });
        statusArea.setEditable(false);
        JButton schedule = new JButton("Schedule interview");
        schedule.addActionListener(e -> withVolunteer(v -> {
            LocalDate d = Forms.date(date.getText(), "Interview date");
            if (d == null) {
                throw new kidscheckin.service.BusinessRuleException("Enter the interview date.");
            }
            LocalDateTime when = d.atTime(Forms.time(time.getText(), "Interview time"));
            controller.onScheduleInterview(v, when, null);
        }));
        JButton outcome = new JButton("Record interview outcome");
        outcome.addActionListener(e -> withVolunteer(v -> recordOutcome()));
        JButton cancel = new JButton("Cancel interview");
        cancel.addActionListener(e -> withVolunteer(v -> controller.onCancelInterview(
                selectedStatus == null ? null : selectedStatus.getInterview())));
        JButton approve = new JButton("Approve volunteer");
        approve.addActionListener(e -> withVolunteer(v -> adminController.onReview(v, true, null)));
        JButton reject = new JButton("Reject");
        reject.addActionListener(e -> withVolunteer(v -> {
            if (JOptionPane.showConfirmDialog(this, "Reject " + v.getFullName() + "?", "Reject",
                    JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                adminController.onReview(v, false, null);
            }
        }));

        Forms.Grid interviewForm = new Forms.Grid();
        interviewForm.row("Interview date (YYYY-MM-DD)", date).row("Time (HH:MM)", time);
        JPanel actions = new JPanel(new GridLayout(3, 2, 4, 4));
        actions.add(schedule);
        actions.add(outcome);
        actions.add(cancel);
        actions.add(new JPanel());
        actions.add(approve);
        actions.add(reject);
        JPanel south = new JPanel(new BorderLayout());
        south.add(interviewForm, BorderLayout.NORTH);
        south.add(actions, BorderLayout.CENTER);

        JPanel right = new JPanel(new BorderLayout(4, 4));
        right.add(new JScrollPane(pendingList), BorderLayout.NORTH);
        right.add(new JScrollPane(statusArea), BorderLayout.CENTER);
        right.add(south, BorderLayout.SOUTH);
        add(Forms.titled(right, "Pending volunteers"));
    }

    @Override
    public void refresh() {
        try {
            queue = new ArrayList<>();
            for (WorkRequest r : controller.loadPastoralQueue()) {
                if (r instanceof VolunteerApplicationRequest && r.getStatus() == WorkRequestStatus.SUBMITTED) {
                    queue.add(r); // open items only; history stays in the database and reports
                }
            }
            queueTable.setModel(Forms.tableModel(Forms.workRequests(queue)));
            Person keep = pendingList.getSelectedValue();
            pending.clear();
            adminController.loadVolunteers(ClearanceStatus.PENDING).forEach(pending::addElement);
            if (keep != null) {
                for (int i = 0; i < pending.size(); i++) {
                    if (pending.get(i).getPersonId() == keep.getPersonId()) {
                        pendingList.setSelectedIndex(i);
                    }
                }
            }
            showStatus();
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        }
    }

    private void showStatus() {
        Person v = pendingList.getSelectedValue();
        if (v == null) {
            selectedStatus = null;
            statusArea.setText("Select a pending volunteer.");
            return;
        }
        try {
            selectedStatus = controller.loadStatusOf(v);
            statusArea.setText(v.getFullName() + "\n\n" + selectedStatus.describeForChurch());
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        }
    }

    private void recordOutcome() {
        JComboBox<InterviewOutcome> box = new JComboBox<>(InterviewOutcome.values());
        JTextArea notes = new JTextArea(4, 30);
        JPanel p = new JPanel(new BorderLayout(4, 4));
        p.add(box, BorderLayout.NORTH);
        p.add(new JScrollPane(notes), BorderLayout.CENTER);
        if (JOptionPane.showConfirmDialog(this, p, "Interview outcome", JOptionPane.OK_CANCEL_OPTION)
                == JOptionPane.OK_OPTION) {
            controller.onCompleteInterview(selectedStatus == null ? null : selectedStatus.getInterview(),
                    (InterviewOutcome) box.getSelectedItem(), notes.getText());
        }
    }

    private interface Action<T> {
        void run(T target);
    }

    private void withApplication(Action<VolunteerApplicationRequest> action) {
        int row = queueTable.getSelectedRow();
        if (row < 0 || !(queue.get(row) instanceof VolunteerApplicationRequest)) {
            JOptionPane.showMessageDialog(this, "Select an application in the queue.");
            return;
        }
        run(() -> action.run((VolunteerApplicationRequest) queue.get(row)));
    }

    private void withVolunteer(Action<Person> action) {
        Person v = pendingList.getSelectedValue();
        if (v == null) {
            JOptionPane.showMessageDialog(this, "Select a pending volunteer.");
            return;
        }
        run(() -> action.run(v));
    }

    private void run(Runnable r) {
        try {
            r.run();
            refresh();
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        }
    }
}
