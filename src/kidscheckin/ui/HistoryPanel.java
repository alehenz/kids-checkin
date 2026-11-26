package kidscheckin.ui;

import java.awt.BorderLayout;
import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import kidscheckin.controller.FamilyController;

/** Parent use case: View check-in history. */
public class HistoryPanel extends JPanel implements Refreshable {

    private final FamilyController controller;
    private final JTable table = new JTable();

    public HistoryPanel(FamilyController controller) {
        this.controller = controller;
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    @Override
    public void refresh() {
        try {
            table.setModel(Forms.tableModel(controller.loadHistory()));
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        }
    }
}
