package kidscheckin.ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import kidscheckin.AppContext;
import kidscheckin.db.DatabaseConnection;
import kidscheckin.model.enums.Role;
import kidscheckin.service.Session;

/** Tabs are built from the user's roles: one person can see parent, volunteer and admin tabs. */
public class MainFrame extends JFrame {

    private final AppContext app;
    private final JTabbedPane tabs = new JTabbedPane();
    private final JLabel statusLabel = new JLabel();
    private final List<Component> shiftGated = new ArrayList<>();

    public MainFrame(AppContext app) {
        super("Kids Check-In");
        this.app = app;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                DatabaseConnection.getInstance().close();
            }
        });

        Session s = app.getSession();
        if (s.hasRole(Role.GUARDIAN)) {
            tabs.addTab("My family", new FamilyPanel(app.getFamilyController()));
            tabs.addTab("Pickup list", new PickupPanel(app.getFamilyController()));
            tabs.addTab("Check-in history", new HistoryPanel(app.getFamilyController()));
        }
        if (s.hasRole(Role.GUARDIAN) || s.hasRole(Role.VOLUNTEER)) {
            tabs.addTab("Volunteering", new VolunteeringPanel(app.getOnboardingController()));
        }
        if (s.hasRole(Role.VOLUNTEER)) {
            tabs.addTab("My shift", new ShiftPanel(app.getShiftController(), this::onShiftStarted));
            gated("Check in child", new CheckInPanel(app.getCheckInController()));
            gated("Check out child", new CheckOutPanel(app.getCheckOutController(), app.getShiftController()));
            gated("Room roster", new RosterPanel(app.getRosterController()));
            gated("Report incident", new IncidentPanel(app.getIncidentController()));
        }
        if (s.hasRole(Role.ADMIN)) {
            tabs.addTab("Onboarding", new PastorOnboardingPanel(app.getOnboardingController(), app.getAdminController()));
            tabs.addTab("Volunteers", new VolunteersPanel(app.getAdminController()));
            tabs.addTab("Family records", new FamilyRecordsPanel(app.getFamilyAdminController()));
            tabs.addTab("Services", new ServicesPanel(app.getAdminController()));
            tabs.addTab("Reports", new ReportsPanel(app.getAdminController()));
            tabs.addTab("Church settings", new ChurchSettingsPanel(app.getOnboardingController()));
        }
        if (s.hasRole(Role.POLICE_CLERK) || s.hasRole(Role.POLICE_SUPERVISOR)) {
            // Second enterprise: Metro Police Service workspace
            tabs.addTab("Records queue", new PoliceRecordsPanel(app.getPoliceController()));
        }
        tabs.addChangeListener(e -> {
            Component c = tabs.getSelectedComponent();
            if (c instanceof Refreshable && c.isEnabled()) {
                ((Refreshable) c).refresh();
            }
        });

        JButton logout = new JButton("Log out");
        logout.addActionListener(e -> {
            dispose();
            new LoginFrame(new AppContext()).setVisible(true);
        });
        JPanel south = new JPanel(new BorderLayout());
        statusLabel.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        south.add(statusLabel, BorderLayout.CENTER);
        south.add(logout, BorderLayout.EAST);
        refreshStatus();

        getContentPane().add(tabs, BorderLayout.CENTER);
        getContentPane().add(south, BorderLayout.SOUTH);
        setSize(980, 640);
        setLocationRelativeTo(null);
        if (tabs.getTabCount() > 0 && tabs.getComponentAt(0) instanceof Refreshable) {
            ((Refreshable) tabs.getComponentAt(0)).refresh();
        }
    }

    /** Volunteer tabs that stay disabled until a shift is started (Check in volunteer precondition). */
    private void gated(String title, Component panel) {
        tabs.addTab(title, panel);
        tabs.setEnabledAt(tabs.getTabCount() - 1, false);
        panel.setEnabled(false);
        shiftGated.add(panel);
    }

    private void onShiftStarted() {
        for (Component c : shiftGated) {
            tabs.setEnabledAt(tabs.indexOfComponent(c), true);
            c.setEnabled(true);
            if (c instanceof CheckOutPanel) {
                ((CheckOutPanel) c).onShiftStarted();
            }
        }
        refreshStatus();
    }

    private void refreshStatus() {
        Session s = app.getSession();
        boolean police = s.hasRole(Role.POLICE_CLERK) || s.hasRole(Role.POLICE_SUPERVISOR);
        String text = (police ? "Metro Police Service" : "Example Church") + "   |   "
                + s.getCurrentUser().getFullName() + "  " + s.getCurrentUser().getRoles();
        if (s.hasShift()) {
            text += "   |   " + s.getCurrentService() + "   |   Duty: " + s.getShift().getDuty();
            if (s.getShiftRoom() != null) {
                text += " (" + s.getShiftRoom().getName() + ")";
            }
        }
        statusLabel.setText(text);
    }
}
