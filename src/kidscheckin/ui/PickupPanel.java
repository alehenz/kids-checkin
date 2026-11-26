package kidscheckin.ui;

import java.awt.BorderLayout;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import kidscheckin.controller.FamilyController;
import kidscheckin.model.AuthorizedPickup;
import kidscheckin.model.ReportTable;

/** Parent use case: Manage pickup list, including the do-not-release list. */
public class PickupPanel extends JPanel implements Refreshable {

    private final FamilyController controller;
    private final JTable table = new JTable();
    private List<AuthorizedPickup> current = List.of();
    private final JTextField name = new JTextField(20);
    private final JTextField relationship = new JTextField(14);
    private final JTextField phone = new JTextField(14);
    private final JCheckBox restricted = new JCheckBox("Do NOT release my children to this person");

    public PickupPanel(FamilyController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        add(Forms.titled(new JScrollPane(table), "People on file (guardians can always pick up)"), BorderLayout.CENTER);

        Forms.Grid form = new Forms.Grid();
        form.row("Full name (as on photo ID)", name).row("Relationship", relationship).row("Phone", phone)
            .full(restricted);
        JButton add = new JButton("Add");
        add.addActionListener(e -> {
            try {
                controller.onAddPickup(name.getText(), relationship.getText(), phone.getText(), restricted.isSelected());
                name.setText("");
                relationship.setText("");
                phone.setText("");
                restricted.setSelected(false);
                refresh();
            } catch (RuntimeException ex) {
                UiErrors.show(this, ex);
            }
        });
        JButton remove = new JButton("Remove selected");
        remove.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(this, "Select a row first.");
                return;
            }
            try {
                controller.onRemovePickup(current.get(row));
                refresh();
            } catch (RuntimeException ex) {
                UiErrors.show(this, ex);
            }
        });
        JPanel buttons = new JPanel();
        buttons.add(add);
        buttons.add(remove);
        form.full(buttons);
        add(Forms.titled(form, "Add a person"), BorderLayout.SOUTH);
    }

    @Override
    public void refresh() {
        try {
            current = controller.loadPickups();
            ReportTable t = new ReportTable("Name", "Relationship", "Phone", "Status");
            for (AuthorizedPickup p : current) {
                t.addRow(p.getFullName(), p.getRelationship(), p.getPhone(),
                        p.isRestricted() ? "DO NOT RELEASE" : "Authorized");
            }
            table.setModel(Forms.tableModel(t));
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        }
    }
}
