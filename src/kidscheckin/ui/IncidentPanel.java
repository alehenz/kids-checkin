package kidscheckin.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import kidscheckin.controller.IncidentController;
import kidscheckin.model.Attendance;
import kidscheckin.model.Room;
import kidscheckin.model.enums.IncidentType;

/** Use case: Report incident. */
public class IncidentPanel extends JPanel implements Refreshable {

    private static final String NONE = "(none)";

    private final IncidentController controller;
    private final JComboBox<IncidentType> typeBox = new JComboBox<>(IncidentType.values());
    private final JComboBox<Object> roomBox = new JComboBox<>();
    private final JComboBox<Object> childBox = new JComboBox<>();
    private final JTextArea description = new JTextArea(8, 40);

    public IncidentPanel(IncidentController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        description.setLineWrap(true);
        description.setWrapStyleWord(true);

        Forms.Grid form = new Forms.Grid();
        form.row("Type", typeBox).row("Room", roomBox).row("Child involved", childBox)
            .row("What happened", new JScrollPane(description));
        add(form, BorderLayout.CENTER);

        JButton submit = new JButton("Submit incident");
        submit.addActionListener(e -> submit());
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.add(submit);
        add(bottom, BorderLayout.SOUTH);
    }

    @Override
    public void refresh() {
        try {
            DefaultComboBoxModel<Object> rooms = new DefaultComboBoxModel<>();
            rooms.addElement(NONE);
            controller.loadRooms().forEach(rooms::addElement);
            roomBox.setModel(rooms);
            DefaultComboBoxModel<Object> kids = new DefaultComboBoxModel<>();
            kids.addElement(NONE);
            controller.loadChildren().forEach(kids::addElement);
            childBox.setModel(kids);
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        }
    }

    private void submit() {
        try {
            Room room = roomBox.getSelectedItem() instanceof Room ? (Room) roomBox.getSelectedItem() : null;
            Attendance child = childBox.getSelectedItem() instanceof Attendance
                    ? (Attendance) childBox.getSelectedItem() : null;
            controller.onReport(room, child, (IncidentType) typeBox.getSelectedItem(), description.getText());
            JOptionPane.showMessageDialog(this, "Incident recorded. Admins will see it in Reports.");
            description.setText("");
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        }
    }
}
