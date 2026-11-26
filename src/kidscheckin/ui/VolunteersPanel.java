package kidscheckin.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.LocalDate;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import kidscheckin.controller.AdminController;
import kidscheckin.model.Person;
import kidscheckin.model.enums.ClearanceStatus;

/** Admin use cases: Register volunteer and Review volunteer. */
public class VolunteersPanel extends JPanel implements Refreshable {

    private final AdminController controller;
    private final DefaultListModel<Person> pending = new DefaultListModel<>();
    private final JList<Person> pendingList = new JList<>(pending);
    private final DefaultListModel<Person> approved = new DefaultListModel<>();
    private final JList<Person> approvedList = new JList<>(approved);
    private final JTextField checkDate = new JTextField(LocalDate.now().toString(), 10);

    public VolunteersPanel(AdminController controller) {
        this.controller = controller;
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        JTabbedPane inner = new JTabbedPane();
        inner.addTab("Review pending", reviewTab());
        inner.addTab("Approved", approvedTab());
        inner.addTab("Register new volunteer", registerTab());
        inner.addTab("Existing adult becomes volunteer", existingTab());
        add(inner, BorderLayout.CENTER);
    }

    private JPanel reviewTab() {
        pendingList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.add(new JScrollPane(pendingList), BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        actions.add(new javax.swing.JLabel("Background check date (YYYY-MM-DD):"));
        actions.add(checkDate);
        JButton approve = new JButton("Approve");
        approve.addActionListener(e -> review(true));
        JButton reject = new JButton("Reject");
        reject.addActionListener(e -> review(false));
        actions.add(approve);
        actions.add(reject);
        p.add(actions, BorderLayout.SOUTH);
        return p;
    }

    private JPanel approvedTab() {
        approvedList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.add(new JScrollPane(approvedList), BorderLayout.CENTER);
        JButton deactivate = new JButton("Deactivate selected");
        deactivate.addActionListener(e -> {
            try {
                controller.onDeactivate(approvedList.getSelectedValue());
                refresh();
            } catch (RuntimeException ex) {
                UiErrors.show(this, ex);
            }
        });
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        south.add(deactivate);
        p.add(south, BorderLayout.SOUTH);
        return p;
    }

    private JPanel registerTab() {
        JTextField first = new JTextField(18);
        JTextField last = new JTextField(18);
        JTextField email = new JTextField(18);
        JTextField phone = new JTextField(18);
        JTextField username = new JTextField(18);
        JPasswordField password = new JPasswordField(18);
        JPasswordField confirm = new JPasswordField(18);
        Forms.Grid form = new Forms.Grid();
        form.row("First name", first).row("Last name", last).row("Email", email).row("Phone", phone)
            .row("Username", username).row("Temporary password", password).row("Confirm password", confirm);
        JButton save = new JButton("Register (status: Pending)");
        save.addActionListener(e -> {
            try {
                controller.onRegisterVolunteer(first.getText(), last.getText(), email.getText(), phone.getText(),
                        username.getText(), password.getPassword(), confirm.getPassword());
                JOptionPane.showMessageDialog(this, "Volunteer registered as Pending. Approve them once "
                        + "background and onboarding checks are back.");
                for (JTextField f : new JTextField[] {first, last, email, phone, username, password, confirm}) {
                    f.setText("");
                }
                refresh();
            } catch (RuntimeException ex) {
                UiErrors.show(this, ex);
            }
        });
        form.full(save);
        JPanel p = new JPanel(new BorderLayout());
        p.add(form, BorderLayout.NORTH);
        return p;
    }

    private JPanel existingTab() {
        JTextField term = new JTextField(16);
        DefaultListModel<Person> results = new DefaultListModel<>();
        JList<Person> list = new JList<>(results);
        JButton search = new JButton("Search");
        Runnable doSearch = () -> {
            try {
                results.clear();
                controller.onSearchAdults(term.getText()).forEach(results::addElement);
            } catch (RuntimeException ex) {
                UiErrors.show(this, ex);
            }
        };
        search.addActionListener(e -> doSearch.run());
        term.addActionListener(e -> doSearch.run());
        JButton add = new JButton("Add as volunteer (Pending)");
        add.addActionListener(e -> {
            try {
                controller.onAddVolunteerRole(list.getSelectedValue());
                JOptionPane.showMessageDialog(this, "Volunteer role added as Pending.");
                refresh();
            } catch (RuntimeException ex) {
                UiErrors.show(this, ex);
            }
        });
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new javax.swing.JLabel("Name:"));
        top.add(term);
        top.add(search);
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        south.add(add);
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.add(top, BorderLayout.NORTH);
        p.add(new JScrollPane(list), BorderLayout.CENTER);
        p.add(south, BorderLayout.SOUTH);
        return p;
    }

    private void review(boolean approve) {
        try {
            controller.onReview(pendingList.getSelectedValue(), approve, Forms.date(checkDate.getText(), "Check date"));
            refresh();
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        }
    }

    @Override
    public void refresh() {
        try {
            pending.clear();
            controller.loadVolunteers(ClearanceStatus.PENDING).forEach(pending::addElement);
            approved.clear();
            controller.loadVolunteers(ClearanceStatus.APPROVED).forEach(approved::addElement);
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        }
    }
}
