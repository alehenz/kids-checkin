package kidscheckin.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import kidscheckin.controller.AdminController;
import kidscheckin.model.ReportTable;
import kidscheckin.model.Service;
import kidscheckin.service.ReportService;

/** Admin use case: Run reports. */
public class ReportsPanel extends JPanel implements Refreshable {

    private final AdminController controller;
    private final JComboBox<Service> serviceBox = new JComboBox<>();
    private final JComboBox<String> reportBox = new JComboBox<>(ReportService.REPORTS);
    private final JTable table = new JTable();
    private final JLabel info = new JLabel(" ");

    public ReportsPanel(AdminController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Service"));
        top.add(serviceBox);
        top.add(new JLabel("Report"));
        top.add(reportBox);
        JButton run = new JButton("Run");
        run.addActionListener(e -> run());
        top.add(run);
        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(info, BorderLayout.SOUTH);
    }

    private void run() {
        try {
            ReportTable t = controller.onRunReport((Service) serviceBox.getSelectedItem(),
                    (String) reportBox.getSelectedItem());
            table.setModel(Forms.tableModel(t));
            info.setText(t.isEmpty() ? "No rows." : t.getRows().size() + " row(s).");
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        }
    }

    @Override
    public void refresh() {
        try {
            serviceBox.setModel(new DefaultComboBoxModel<>(controller.loadReportServices().toArray(new Service[0])));
            if (serviceBox.getItemCount() > 0) {
                serviceBox.setSelectedIndex(serviceBox.getItemCount() - 1);
            }
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        }
    }
}
