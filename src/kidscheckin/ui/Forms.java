package kidscheckin.ui;

import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.table.DefaultTableModel;
import kidscheckin.model.ReportTable;
import kidscheckin.service.BusinessRuleException;

/** Small layout and parsing helpers shared by the panels. */
final class Forms {

    private Forms() { }

    /** A two-column label/field form. Call row() for each field. */
    static class Grid extends JPanel {
        private int y = 0;

        Grid() {
            super(new GridBagLayout());
            setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        }

        Grid row(String label, Component field) {
            GridBagConstraints c = new GridBagConstraints();
            c.insets = new Insets(3, 4, 3, 4);
            c.anchor = GridBagConstraints.WEST;
            c.gridx = 0;
            c.gridy = y;
            add(new JLabel(label), c);
            c.gridx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            c.weightx = 1;
            add(field, c);
            y++;
            return this;
        }

        Grid full(Component comp) {
            GridBagConstraints c = new GridBagConstraints();
            c.insets = new Insets(3, 4, 3, 4);
            c.gridx = 0;
            c.gridy = y++;
            c.gridwidth = 2;
            c.fill = GridBagConstraints.HORIZONTAL;
            add(comp, c);
            return this;
        }
    }

    /** Parses yyyy-MM-dd. Blank returns null. */
    static LocalDate date(String text, String label) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(text.trim());
        } catch (DateTimeParseException e) {
            throw new BusinessRuleException(label + " must be in the format YYYY-MM-DD.");
        }
    }

    /** Parses HH:mm (24-hour). */
    static LocalTime time(String text, String label) {
        try {
            return LocalTime.parse(text.trim());
        } catch (DateTimeParseException | NullPointerException e) {
            throw new BusinessRuleException(label + " must be in the format HH:MM (24-hour), for example 09:30.");
        }
    }

    /** Read-only JTable model from a report result. */
    static DefaultTableModel tableModel(ReportTable table) {
        DefaultTableModel model = new DefaultTableModel(table.getColumns(), 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        for (Object[] row : table.getRows()) {
            model.addRow(row);
        }
        return model;
    }

    /** Table rows for a list of work requests (any subclass): polymorphic getSummary(). */
    static ReportTable workRequests(java.util.List<kidscheckin.model.workrequest.WorkRequest> list) {
        java.time.format.DateTimeFormatter f = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd");
        ReportTable t = new ReportTable("#", "Type", "Status", "From", "About", "Assigned to", "Created", "Summary");
        for (kidscheckin.model.workrequest.WorkRequest r : list) {
            t.addRow(r.getRequestId(), r.getType(), r.getStatus(), r.getSenderName(), r.getSubjectName(),
                    r.getAssignedName() == null ? "-" : r.getAssignedName(),
                    r.getCreatedAt() == null ? "" : r.getCreatedAt().format(f), r.getSummary());
        }
        return t;
    }

    static JPanel titled(Component comp, String title) {
        JPanel p = new JPanel(new java.awt.BorderLayout());
        p.setBorder(BorderFactory.createTitledBorder(title));
        p.add(comp, java.awt.BorderLayout.CENTER);
        return p;
    }
}
