package kidscheckin.ui;

import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import kidscheckin.controller.ShiftController;
import kidscheckin.model.Room;
import kidscheckin.model.Service;
import kidscheckin.model.enums.Duty;

/** Use case: Check in volunteer. */
public class ShiftPanel extends JPanel {

    private final ShiftController controller;
    private final Runnable onShiftStarted;
    private final JComboBox<Service> serviceBox = new JComboBox<>();
    private final JComboBox<Duty> dutyBox = new JComboBox<>(Duty.values());
    private final JComboBox<Room> roomBox = new JComboBox<>();
    private final JButton startButton = new JButton("Start my shift");

    public ShiftPanel(ShiftController controller, Runnable onShiftStarted) {
        this.controller = controller;
        this.onShiftStarted = onShiftStarted;
        setLayout(new GridBagLayout());
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 6);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0; c.gridy = 0; add(new JLabel("Service"), c);
        c.gridx = 1; add(serviceBox, c);
        c.gridx = 0; c.gridy = 1; add(new JLabel("Duty"), c);
        c.gridx = 1; add(dutyBox, c);
        c.gridx = 0; c.gridy = 2; add(new JLabel("Room"), c);
        c.gridx = 1; add(roomBox, c);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        JButton refresh = new JButton("Refresh services");
        refresh.addActionListener(e -> loadData());
        buttons.add(refresh);
        buttons.add(startButton);
        c.gridx = 1; c.gridy = 3; add(buttons, c);

        dutyBox.addActionListener(e -> roomBox.setEnabled(dutyBox.getSelectedItem() == Duty.ROOM));
        dutyBox.setSelectedItem(Duty.COUNTER);
        startButton.addActionListener(e -> startShift());
        loadData();
    }

    private void loadData() {
        try {
            serviceBox.setModel(new DefaultComboBoxModel<>(controller.loadOpenServices().toArray(new Service[0])));
            roomBox.setModel(new DefaultComboBoxModel<>(controller.loadRooms().toArray(new Room[0])));
            roomBox.setEnabled(dutyBox.getSelectedItem() == Duty.ROOM);
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        }
    }

    private void startShift() {
        try {
            Duty duty = (Duty) dutyBox.getSelectedItem();
            Room room = duty == Duty.ROOM ? (Room) roomBox.getSelectedItem() : null;
            controller.startShift((Service) serviceBox.getSelectedItem(), duty, room);
            serviceBox.setEnabled(false);
            dutyBox.setEnabled(false);
            roomBox.setEnabled(false);
            startButton.setEnabled(false);
            JOptionPane.showMessageDialog(this, "Shift started. You can now check children in and out.");
            onShiftStarted.run();
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        }
    }
}
