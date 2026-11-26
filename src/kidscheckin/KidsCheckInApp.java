package kidscheckin;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import kidscheckin.ui.LoginFrame;

/** Entry point. Set this as the Main Class in NetBeans project properties (Run). */
public class KidsCheckInApp {

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // Default look and feel is fine.
        }
        SwingUtilities.invokeLater(() -> new LoginFrame(new AppContext()).setVisible(true));
    }
}
