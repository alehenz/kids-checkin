package kidscheckin.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import kidscheckin.controller.OnboardingController;
import kidscheckin.model.enums.WorkRequestStatus;
import kidscheckin.model.workrequest.InterviewRequest;
import kidscheckin.model.workrequest.OnboardingStatus;
import kidscheckin.model.workrequest.WorkRequest;

/** The applicant's side of onboarding: apply, police check, consent to share, confirm interview. */
public class VolunteeringPanel extends JPanel implements Refreshable {

    private final OnboardingController controller;
    private final JTextArea statusArea = new JTextArea(8, 50);
    private final JTable table = new JTable();
    private OnboardingStatus status;

    public VolunteeringPanel(OnboardingController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        statusArea.setEditable(false);

        JButton apply = new JButton("Apply to volunteer");
        apply.addActionListener(e -> apply());
        JButton check = new JButton("Submit police check");
        check.addActionListener(e -> submitCheck());
        JButton consent = new JButton("Consent to share result with church");
        consent.addActionListener(e -> consent());
        JButton confirm = new JButton("Confirm interview");
        confirm.addActionListener(e -> confirmInterview());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(apply);
        buttons.add(check);
        buttons.add(consent);
        buttons.add(confirm);

        JPanel top = new JPanel(new BorderLayout());
        top.add(Forms.titled(new JScrollPane(statusArea), "My onboarding steps"), BorderLayout.CENTER);
        top.add(buttons, BorderLayout.SOUTH);
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, top,
                Forms.titled(new JScrollPane(table), "My work requests"));
        split.setResizeWeight(0.5);
        add(split, BorderLayout.CENTER);
    }

    @Override
    public void refresh() {
        try {
            status = controller.loadMyStatus();
            statusArea.setText(status.describeForApplicant()
                    + (controller.getMe().isApprovedVolunteer() ? "\nYou are an APPROVED volunteer." : ""));
            List<WorkRequest> mine = controller.loadMyRequests();
            table.setModel(Forms.tableModel(Forms.workRequests(mine)));
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        }
    }

    private void apply() {
        String msg = JOptionPane.showInputDialog(this, "Why would you like to serve in the kids ministry?");
        if (msg == null) {
            return;
        }
        act(() -> controller.onApply(msg), "Application sent to the pastoral office.");
    }

    private void submitCheck() {
        JCheckBox consentBox = new JCheckBox("I consent to a vulnerable sector check");
        JCheckBox feeBox = new JCheckBox("I have paid the police check fee");
        JPanel p = new JPanel(new BorderLayout());
        String code = controller.getChurchCode();
        p.add(new JLabel("Church organization code: " + (code == null ? "(not set)" : code)), BorderLayout.NORTH);
        JPanel boxes = new JPanel(new java.awt.GridLayout(2, 1));
        boxes.add(consentBox);
        boxes.add(feeBox);
        p.add(boxes, BorderLayout.CENTER);
        if (JOptionPane.showConfirmDialog(this, p, "Submit to Metro Police Service", JOptionPane.OK_CANCEL_OPTION)
                == JOptionPane.OK_OPTION) {
            act(() -> controller.onSubmitPoliceCheck(feeBox.isSelected(), consentBox.isSelected()),
                    "Police check submitted. Results usually take about a month.");
        }
    }

    private void consent() {
        if (JOptionPane.showConfirmDialog(this, "Allow the police to release your result directly to the church?\n"
                + "The church will see only the result the police release, never a copy you upload.",
                "Consent to disclosure", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            act(controller::onConsentToDisclose, "Consent sent to the police. They will release the result to the church.");
        }
    }

    private void confirmInterview() {
        InterviewRequest i = status == null ? null : status.getInterview();
        if (i == null || i.getStatus() != WorkRequestStatus.SCHEDULED) {
            JOptionPane.showMessageDialog(this, "You have no scheduled interview to confirm.");
            return;
        }
        act(() -> controller.onConfirmInterview(i), "Interview confirmed.");
    }

    private void act(Runnable action, String ok) {
        try {
            action.run();
            JOptionPane.showMessageDialog(this, ok);
            refresh();
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        }
    }
}
