package kidscheckin.ui;

import java.awt.Component;
import javax.swing.JOptionPane;
import kidscheckin.dao.DataAccessException;
import kidscheckin.service.BusinessRuleException;

/** One place to decide how errors look, so every panel behaves the same. */
final class UiErrors {

    private UiErrors() { }

    static void show(Component parent, RuntimeException e) {
        if (e instanceof BusinessRuleException) {
            JOptionPane.showMessageDialog(parent, e.getMessage(), "Cannot continue",
                    JOptionPane.WARNING_MESSAGE);
        } else if (e instanceof DataAccessException) {
            String detail = e.getCause() != null ? "\n\nDetail: " + e.getCause().getMessage() : "";
            JOptionPane.showMessageDialog(parent, e.getMessage() + detail, "Database error",
                    JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        } else {
            JOptionPane.showMessageDialog(parent, "Unexpected error: " + e.getMessage(), "Error",
                    JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }
}
