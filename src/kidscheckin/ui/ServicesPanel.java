package kidscheckin.ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.time.LocalDateTime;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import kidscheckin.controller.AdminController;
import kidscheckin.model.Service;

/** Admin use case: Schedule service, then open and close it. */
public class ServicesPanel extends JPanel implements Refreshable {

    private final AdminController controller;
    private final DefaultListModel<Service> services = new DefaultListModel<>();
    private final JList<Service> list = new JList<>(services);
    private final JTextField name = new JTextField("Sunday 11 AM", 16);
    private final JTextField date = new JTextField(LocalDate.now().toString(), 10);
    private final JTextField time = new JTextField("11:00", 6);

    public ServicesPanel(AdminController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> l, Object value, int index,
                                                          boolean selected, boolean focus) {
                Service s = (Service) value;
                return super.getListCellRendererComponent(l, s + "   [" + s.getStatus() + "]", index, selected, focus);
            }
        });
        JButton open = new JButton("Open selected");
        open.addActionListener(e -> act(() -> controller.onOpen(list.getSelectedValue())));
        JButton close = new JButton("Close selected");
        close.addActionListener(e -> act(() -> controller.onClose(list.getSelectedValue())));
        JPanel listButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        listButtons.add(open);
        listButtons.add(close);
        JPanel listPanel = new JPanel(new BorderLayout());
        listPanel.add(new JScrollPane(list), BorderLayout.CENTER);
        listPanel.add(listButtons, BorderLayout.SOUTH);
        add(Forms.titled(listPanel, "Services (last 7 days and upcoming)"), BorderLayout.CENTER);

        Forms.Grid form = new Forms.Grid();
        form.row("Name", name).row("Date (YYYY-MM-DD)", date).row("Start time (HH:MM)", time);
        JButton schedule = new JButton("Schedule");
        schedule.addActionListener(e -> act(() -> {
            LocalDate d = Forms.date(date.getText(), "Date");
            if (d == null) {
                throw new kidscheckin.service.BusinessRuleException("Enter a date.");
            }
            LocalDateTime start = d.atTime(Forms.time(time.getText(), "Start time"));
            controller.onSchedule(name.getText(), start);
        }));
        form.full(schedule);
        add(Forms.titled(form, "Schedule a service"), BorderLayout.SOUTH);
    }

    private void act(Runnable action) {
        try {
            action.run();
            refresh();
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        }
    }

    @Override
    public void refresh() {
        try {
            services.clear();
            controller.loadServices().forEach(services::addElement);
        } catch (RuntimeException ex) {
            UiErrors.show(this, ex);
        }
    }
}
