package kidscheckin.ui;

import java.awt.BorderLayout;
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
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import kidscheckin.controller.CheckOutController;
import kidscheckin.controller.ShiftController;
import kidscheckin.model.Attendance;
import kidscheckin.model.Room;
import kidscheckin.service.CheckOutService.CodeLookup;

/**
 * Use case: Check out child. USB barcode scanners type the code and press Enter,
 * so the code field's ActionListener works the same for scanning and typing.
 */
public class CheckOutPanel extends JPanel {

    private final CheckOutController controller;
    private final ShiftController shiftController;
    private final JComboBox<Room> roomBox = new JComboBox<>();
    private final JTextField codeField = new JTextField(10);
    private final DefaultListModel<Attendance> resultModel = new DefaultListModel<>();
    private final JList<Attendance> resultList = new JList<>(resultModel);
    private final JLabel infoLabel = new JLabel(" ");
    private CodeLookup currentLookup;

    public CheckOutPanel(CheckOutController controller, ShiftController shiftController) {
        this.controller = controller;
        this.shiftController = shiftController;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel top = new JPanel();
        top.add(new JLabel("Room"));
        top.add(roomBox);
        top.add(new JLabel("Scan or type code:"));
        top.add(codeField);
        JButton verifyButton = new JButton("Verify");
        top.add(verifyButton);
        verifyButton.addActionListener(e -> doVerify());
        codeField.addActionListener(e -> doVerify());
        add(top, BorderLayout.NORTH);

        resultList.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        JPanel center = new JPanel(new BorderLayout());
        center.setBorder(BorderFactory.createTitledBorder("Children released to this code"));
        center.add(new JScrollPane(resultList), BorderLayout.CENTER);
        center.add(infoLabel, BorderLayout.SOUTH);
        add(center, BorderLayout.CENTER);

        JButton checkOutButton = new JButton("Check out selected");
        checkOutButton.addActionListener(e -> doCheckOut());
        JButton noCodeButton = new JButton("No valid code (photo ID)");
        noCodeButton.addActionListener(e -> openOverride());
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(noCodeButton, BorderLayout.WEST);
        bottom.add(checkOutButton, BorderLayout.EAST);
        add(bottom, BorderLayout.SOUTH);
    }

    /** Called by MainFrame once a shift exists: load rooms and default to the shift room. */
    void onShiftStarted() {
        try {
            roomBox.setModel(new DefaultComboBoxModel<>(shiftController.loadRooms().toArray(new Room[0])));
            Room shiftRoom = controller.getShiftRoom();
            if (shiftRoom != null) {
                for (int i = 0; i < roomBox.getItemCount(); i++) {
                    if (roomBox.getItemAt(i).getRoomId() == shiftRoom.getRoomId()) {
                        roomBox.setSelectedIndex(i);
                    }
                }
            }
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        }
    }

    private void doVerify() {
        resultModel.clear();
        currentLookup = null;
        infoLabel.setText(" ");
        try {
            currentLookup = controller.onCodeEntered(codeField.getText(), (Room) roomBox.getSelectedItem());
            currentLookup.getChildren().forEach(resultModel::addElement);
            resultList.setSelectionInterval(0, resultModel.size() - 1);
            infoLabel.setText("Code verified. Confirm the children leaving, then check out.");
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        } finally {
            codeField.selectAll(); // ready for the next scan
        }
    }

    /** Alternate flow 2b: release only after photo ID and a second (admin) approval. */
    private void openOverride() {
        Room room = (Room) roomBox.getSelectedItem();
        if (room == null) {
            JOptionPane.showMessageDialog(this, "Select the room first.");
            return;
        }
        new OverrideDialog(SwingUtilities.getWindowAncestor(this), controller, room,
                !codeField.getText().isBlank()).setVisible(true);
        resultModel.clear();
        currentLookup = null;
    }

    private void doCheckOut() {
        if (currentLookup == null) {
            JOptionPane.showMessageDialog(this, "Verify a code first.");
            return;
        }
        try {
            boolean expired = controller.onCheckOut(currentLookup, resultList.getSelectedValuesList());
            String msg = "Checked out.";
            if (expired) {
                msg += " All children under this code are out; the code is now expired.";
            }
            JOptionPane.showMessageDialog(this, msg);
            resultModel.clear();
            currentLookup = null;
            codeField.setText("");
            infoLabel.setText(" ");
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        }
    }
}
