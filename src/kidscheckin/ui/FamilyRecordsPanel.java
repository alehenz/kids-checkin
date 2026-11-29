package kidscheckin.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import kidscheckin.controller.FamilyAdminController;
import kidscheckin.model.Child;
import kidscheckin.model.Household;
import kidscheckin.model.Person;
import kidscheckin.model.workrequest.RemovalRequest;
import kidscheckin.model.workrequest.WorkRequest;

/** Pastor-only: removal requests, deactivate/reactivate, permanent delete, and merge duplicates. */
public class FamilyRecordsPanel extends JPanel implements Refreshable {

    private final FamilyAdminController controller;
    private final JTable queueTable = new JTable();
    private List<RemovalRequest> queue = new ArrayList<>();
    private final JTextField searchField = new JTextField(16);
    private final DefaultListModel<Household> households = new DefaultListModel<>();
    private final JList<Household> householdList = new JList<>(households);
    private final DefaultListModel<Child> children = new DefaultListModel<>();
    private final JList<Child> childList = new JList<>(children);
    private final DefaultListModel<Person> members = new DefaultListModel<>();
    private final JList<Person> memberList = new JList<>(members);

    public FamilyRecordsPanel(FamilyAdminController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        // Top: Removal Request work queue
        JButton accept = new JButton("Accept (deactivate)");
        accept.addActionListener(e -> withRequest(r -> {
            String note = JOptionPane.showInputDialog(this, "Note for the family (optional):");
            if (note != null) {
                controller.onAcceptRemoval(r, note);
            }
        }));
        JButton decline = new JButton("Decline");
        decline.addActionListener(e -> withRequest(r -> {
            String reason = JOptionPane.showInputDialog(this, "Reason, shared with the family:");
            if (reason != null) {
                controller.onDeclineRemoval(r, reason);
            }
        }));
        JPanel queueButtons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        queueButtons.add(accept);
        queueButtons.add(decline);
        JPanel queuePanel = new JPanel(new BorderLayout());
        JScrollPane queueScroll = new JScrollPane(queueTable);
        queueScroll.setPreferredSize(new java.awt.Dimension(400, 110));
        queuePanel.add(queueScroll, BorderLayout.CENTER);
        queuePanel.add(queueButtons, BorderLayout.SOUTH);
        add(Forms.titled(queuePanel, "Removal requests from families"), BorderLayout.NORTH);

        // Center: search and records
        JPanel search = new JPanel(new FlowLayout(FlowLayout.LEFT));
        search.add(new JLabel("Find family (any name, includes inactive):"));
        search.add(searchField);
        JButton find = new JButton("Search");
        find.addActionListener(e -> doSearch());
        searchField.addActionListener(e -> doSearch());
        search.add(find);
        JButton merge = new JButton("Merge selected family into...");
        merge.addActionListener(e -> doMerge());
        search.add(merge);

        householdList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        householdList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadFamily();
            }
        });
        childList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        memberList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JPanel lists = new JPanel(new GridLayout(1, 3, 8, 8));
        lists.add(Forms.titled(new JScrollPane(householdList), "Families"));
        lists.add(Forms.titled(withButtons(new JScrollPane(childList),
                button("Deactivate", () -> {
                    Child c = requireChild();
                    String reason = JOptionPane.showInputDialog(this, "Reason for deactivating " + c.getFullName() + ":");
                    if (reason != null) {
                        controller.onDeactivateChild(c, reason);
                    }
                }),
                button("Reactivate", () -> controller.onReactivateChild(requireChild())),
                button("Delete permanently", () -> {
                    Child c = requireChild();
                    if (confirm("Permanently delete " + c.getFullName() + "? Only allowed with no history.")) {
                        controller.onDeleteChild(c);
                    }
                })), "Children"));
        lists.add(Forms.titled(withButtons(new JScrollPane(memberList),
                button("Deactivate", () -> {
                    Person p = requireMember();
                    String reason = JOptionPane.showInputDialog(this, "Reason for deactivating " + p.getFullName() + ":");
                    if (reason != null) {
                        controller.onDeactivateGuardian(p, reason);
                    }
                }),
                button("Reactivate", () -> controller.onReactivateGuardian(requireMember())),
                button("Delete permanently", () -> {
                    Person p = requireMember();
                    if (confirm("Permanently delete " + p.getFullName() + "? Only allowed with no history.")) {
                        controller.onDeleteGuardian(p);
                    }
                })), "Guardians"));

        JPanel center = new JPanel(new BorderLayout());
        center.add(search, BorderLayout.NORTH);
        center.add(lists, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);
    }

    @Override
    public void refresh() {
        try {
            queue = controller.loadRemovalQueue();
            queueTable.setModel(Forms.tableModel(Forms.workRequests(new ArrayList<WorkRequest>(queue))));
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        }
    }

    private void doSearch() {
        try {
            households.clear();
            children.clear();
            members.clear();
            controller.onSearch(searchField.getText()).forEach(households::addElement);
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        }
    }

    private void loadFamily() {
        children.clear();
        members.clear();
        Household h = householdList.getSelectedValue();
        if (h == null) {
            return;
        }
        try {
            controller.loadChildren(h).forEach(children::addElement);
            controller.loadMembers(h).forEach(members::addElement);
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        }
    }

    private void doMerge() {
        Household duplicate = householdList.getSelectedValue();
        if (duplicate == null || households.size() < 2) {
            JOptionPane.showMessageDialog(this, "Search so both families are listed, then select the DUPLICATE.");
            return;
        }
        List<Household> others = new ArrayList<>();
        for (int i = 0; i < households.size(); i++) {
            if (households.get(i).getHouseholdId() != duplicate.getHouseholdId()) {
                others.add(households.get(i));
            }
        }
        JComboBox<Household> keepBox = new JComboBox<>(others.toArray(new Household[0]));
        JPanel p = new JPanel(new BorderLayout(4, 4));
        p.add(new JLabel("Move everything from \"" + duplicate + "\" into:"), BorderLayout.NORTH);
        p.add(keepBox, BorderLayout.CENTER);
        if (JOptionPane.showConfirmDialog(this, p, "Merge families", JOptionPane.OK_CANCEL_OPTION)
                == JOptionPane.OK_OPTION) {
            runAction(() -> controller.onMerge(duplicate, (Household) keepBox.getSelectedItem()));
            JOptionPane.showMessageDialog(this, "Search again to see the result. Remove any duplicate child "
                    + "or guardian records that came across.");
        }
    }

    private JPanel withButtons(JScrollPane list, JButton... buttons) {
        JPanel b = new JPanel(new GridLayout(buttons.length, 1, 4, 4));
        for (JButton btn : buttons) {
            b.add(btn);
        }
        JPanel p = new JPanel(new BorderLayout(4, 4));
        p.add(list, BorderLayout.CENTER);
        p.add(b, BorderLayout.SOUTH);
        return p;
    }

    private JButton button(String label, Runnable action) {
        JButton b = new JButton(label);
        b.addActionListener(e -> runAction(action));
        return b;
    }

    private void runAction(Runnable action) {
        try {
            action.run();
            loadFamily();
            refresh();
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        }
    }

    private Child requireChild() {
        Child c = childList.getSelectedValue();
        if (c == null) {
            throw new kidscheckin.service.BusinessRuleException("Select a child.");
        }
        return c;
    }

    private Person requireMember() {
        Person p = memberList.getSelectedValue();
        if (p == null) {
            throw new kidscheckin.service.BusinessRuleException("Select a guardian.");
        }
        return p;
    }

    private boolean confirm(String message) {
        return JOptionPane.showConfirmDialog(this, message, "Confirm", JOptionPane.OK_CANCEL_OPTION)
                == JOptionPane.OK_OPTION;
    }

    private interface Action {
        void run(RemovalRequest r);
    }

    private void withRequest(Action action) {
        int row = queueTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a removal request first.");
            return;
        }
        runAction(() -> action.run(queue.get(row)));
    }
}
