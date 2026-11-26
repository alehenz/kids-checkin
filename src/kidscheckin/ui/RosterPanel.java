package kidscheckin.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import kidscheckin.controller.RosterController;
import kidscheckin.model.Attendance;
import kidscheckin.model.Room;
import kidscheckin.service.RosterService;

/** Use cases: View room roster and Undo check-in. */
public class RosterPanel extends JPanel implements Refreshable {

    private static final String HALLWAY = "Hallway / counter volunteers";

    private final RosterController controller;
    private final JComboBox<Object> roomBox = new JComboBox<>();
    private final DefaultListModel<Attendance> children = new DefaultListModel<>();
    private final JList<Attendance> childList = new JList<>(children);
    private final DefaultListModel<String> volunteers = new DefaultListModel<>();
    private final JLabel ratioLabel = new JLabel(" ");
    private boolean loadingRooms;

    public RosterPanel(RosterController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Room"));
        top.add(roomBox);
        JButton reload = new JButton("Refresh");
        reload.addActionListener(e -> loadRoster());
        top.add(reload);
        roomBox.addActionListener(e -> {
            if (!loadingRooms) {
                loadRoster();
            }
        });
        add(top, BorderLayout.NORTH);

        childList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JPanel lists = new JPanel(new GridLayout(1, 2, 8, 8));
        lists.add(Forms.titled(new JScrollPane(childList), "Children checked in"));
        lists.add(Forms.titled(new JScrollPane(new JList<>(volunteers)), "Volunteers on duty"));
        add(lists, BorderLayout.CENTER);

        JButton undo = new JButton("Undo selected check-in");
        undo.addActionListener(e -> undo());
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(ratioLabel, BorderLayout.CENTER);
        bottom.add(undo, BorderLayout.EAST);
        add(bottom, BorderLayout.SOUTH);
    }

    @Override
    public void refresh() {
        try {
            loadingRooms = true;
            Object previous = roomBox.getSelectedItem();
            DefaultComboBoxModel<Object> model = new DefaultComboBoxModel<>();
            model.addElement("All rooms");
            for (Room r : controller.loadRooms()) {
                model.addElement(r);
            }
            model.addElement(HALLWAY);
            roomBox.setModel(model);
            Room shiftRoom = controller.getShiftRoom();
            selectRoom(previous != null ? previous : shiftRoom);
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        } finally {
            loadingRooms = false;
        }
        loadRoster();
    }

    private void selectRoom(Object target) {
        if (target == null) {
            return;
        }
        for (int i = 0; i < roomBox.getItemCount(); i++) {
            Object item = roomBox.getItemAt(i);
            boolean sameRoom = item instanceof Room && target instanceof Room
                    && ((Room) item).getRoomId() == ((Room) target).getRoomId();
            if (sameRoom || item.equals(target)) {
                roomBox.setSelectedIndex(i);
                return;
            }
        }
    }

    private void loadRoster() {
        children.clear();
        volunteers.clear();
        ratioLabel.setText(" ");
        Object sel = roomBox.getSelectedItem();
        try {
            if (HALLWAY.equals(sel)) {
                controller.loadVolunteers(null).forEach(volunteers::addElement);
                return;
            }
            Room room = sel instanceof Room ? (Room) sel : null;
            controller.loadChildren(room).forEach(children::addElement);
            if (room != null) {
                List<String> v = controller.loadVolunteers(room);
                v.forEach(volunteers::addElement);
                String counts = children.size() + " / " + room.getCapacity() + " children, " + v.size() + " adult(s).";
                if (!children.isEmpty() && v.size() < RosterService.MIN_ADULTS_PER_ROOM) {
                    ratioLabel.setText("WARNING: two-adult rule not met. " + counts);
                } else {
                    ratioLabel.setText(counts);
                }
            } else {
                ratioLabel.setText(children.size() + " children checked in across all rooms.");
            }
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        }
    }

    private void undo() {
        Attendance a = childList.getSelectedValue();
        if (a == null) {
            JOptionPane.showMessageDialog(this, "Select a child first.");
            return;
        }
        int ok = JOptionPane.showConfirmDialog(this, "Undo the check-in for " + a.getChild()
                + "? The record is kept as Cancelled, with your name and the time.", "Undo check-in",
                JOptionPane.OK_CANCEL_OPTION);
        if (ok != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            boolean closed = controller.onUndo(a);
            JOptionPane.showMessageDialog(this, "Check-in undone." + (closed
                    ? " No children remain under the family's code, so the parent tag no longer releases anyone."
                    : ""));
            loadRoster();
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        }
    }
}
