package kidscheckin.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.util.List;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import kidscheckin.controller.CheckOutController;
import kidscheckin.model.Attendance;
import kidscheckin.model.Household;
import kidscheckin.model.Room;

/** Alternate flow 2b: no valid code. Photo ID name check, then an admin approves in person. */
public class OverrideDialog extends JDialog {

    private final CheckOutController controller;
    private final Room room;
    private final JTextField searchField = new JTextField(16);
    private final DefaultListModel<Household> families = new DefaultListModel<>();
    private final JList<Household> familyList = new JList<>(families);
    private final DefaultListModel<Attendance> kids = new DefaultListModel<>();
    private final JList<Attendance> kidList = new JList<>(kids);
    private final JTextField nameOnId = new JTextField(20);
    private final JCheckBox wrongCode = new JCheckBox("A code was presented but did not match");
    private final JTextField approverUser = new JTextField(14);
    private final JPasswordField approverPass = new JPasswordField(14);
    private final JTextField note = new JTextField(24);

    public OverrideDialog(Window owner, CheckOutController controller, Room room, boolean codeWasTyped) {
        super(owner, "No valid code: release by photo ID (" + room.getName() + ")", ModalityType.APPLICATION_MODAL);
        this.controller = controller;
        this.room = room;
        wrongCode.setSelected(codeWasTyped);

        JPanel search = new JPanel(new FlowLayout(FlowLayout.LEFT));
        search.add(new JLabel("Family (any name):"));
        search.add(searchField);
        JButton find = new JButton("Find");
        find.addActionListener(e -> findFamily());
        searchField.addActionListener(e -> findFamily());
        search.add(find);

        familyList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        familyList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadKids();
            }
        });
        kidList.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        JPanel lists = new JPanel(new GridLayout(1, 2, 8, 8));
        lists.add(Forms.titled(new JScrollPane(familyList), "Families"));
        lists.add(Forms.titled(new JScrollPane(kidList), "Children in this room"));

        Forms.Grid form = new Forms.Grid();
        form.row("Full name on photo ID", nameOnId).full(wrongCode)
            .full(new JLabel("Admin approval (second person, in person):"))
            .row("Admin username", approverUser).row("Admin password", approverPass)
            .row("Note (optional)", note);

        JButton release = new JButton("Verify and release");
        release.addActionListener(e -> release());
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(form, BorderLayout.CENTER);
        JPanel btn = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        btn.add(release);
        bottom.add(btn, BorderLayout.SOUTH);

        getContentPane().add(search, BorderLayout.NORTH);
        getContentPane().add(lists, BorderLayout.CENTER);
        getContentPane().add(bottom, BorderLayout.SOUTH);
        setSize(640, 560);
        setLocationRelativeTo(owner);
    }

    private void findFamily() {
        try {
            families.clear();
            kids.clear();
            controller.onSearchFamily(searchField.getText()).forEach(families::addElement);
            if (families.size() == 1) {
                familyList.setSelectedIndex(0);
            }
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        }
    }

    private void loadKids() {
        kids.clear();
        Household h = familyList.getSelectedValue();
        if (h == null) {
            return;
        }
        try {
            List<Attendance> list = controller.onFamilySelected(h, room);
            list.forEach(kids::addElement);
            kidList.setSelectionInterval(0, kids.size() - 1);
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        }
    }

    private void release() {
        try {
            boolean expired = controller.onOverrideCheckOut(familyList.getSelectedValue(),
                    kidList.getSelectedValuesList(), nameOnId.getText(), wrongCode.isSelected(),
                    approverUser.getText(), approverPass.getPassword(), note.getText(), room);
            JOptionPane.showMessageDialog(this, "Released and recorded as an approved override."
                    + (expired ? " The family's code is now expired." : ""));
            dispose();
        } catch (RuntimeException ex) {
            approverPass.setText("");
            UiErrors.show(this, ex);
        }
    }
}
