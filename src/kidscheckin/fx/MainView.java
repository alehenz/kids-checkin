package kidscheckin.fx;

import java.util.ArrayList;
import java.util.List;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import kidscheckin.AppContext;
import kidscheckin.model.enums.Role;
import kidscheckin.service.Session;

/**
 * The main shell: a vertical sidebar of pages on the left, built from the user's
 * roles, and the selected page on the right under a header.
 */
class MainView extends BorderPane {

    private final AppContext app;
    private final Session session;
    private final ToggleGroup navGroup = new ToggleGroup();
    private final List<ToggleButton> shiftGated = new ArrayList<>();
    private final Label pageTitle = Ui.label("", "page-title");
    private final Label pageSubtitle = Ui.label("", "page-subtitle");
    private final Label contextChip = new Label();
    private final VBox sidebar = new VBox();

    MainView(AppContext app) {
        this.app = app;
        this.session = app.getSession();
        boolean police = session.hasRole(Role.POLICE_CLERK) || session.hasRole(Role.POLICE_SUPERVISOR);
        String theme = police ? "theme-police" : "theme-church";
        getStyleClass().add(theme);
        Ui.setTheme(theme);

        buildSidebar(police);
        setLeft(sidebar);

        contextChip.getStyleClass().add("context-chip");
        VBox titles = new VBox(2, pageTitle, pageSubtitle);
        HBox header = new HBox(titles, Ui.spacer(), contextChip);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("header");
        setTop(header);
        updateContextChip();

        if (!navGroup.getToggles().isEmpty()) {
            ToggleButton first = (ToggleButton) navGroup.getToggles().get(0);
            first.setSelected(true);
            first.fire();
        }
    }

    private void buildSidebar(boolean police) {
        sidebar.getStyleClass().add("sidebar");

        Label mark = new Label(police ? "P" : "K");
        mark.getStyleClass().add("brand-mark");
        VBox brandText = new VBox(Ui.label("Kids Check-In", "brand-title"),
                Ui.label(police ? "Metro Police Service" : "Example Church", "brand-subtitle"));
        HBox brand = new HBox(10, mark, brandText);
        brand.setAlignment(Pos.CENTER_LEFT);

        VBox user = new VBox(Ui.label(session.getCurrentUser().getFullName(), "user-name"),
                Ui.label(rolesText(), "user-roles"));
        user.getStyleClass().add("user-card");
        VBox.setMargin(user, new javafx.geometry.Insets(18, 0, 6, 0));

        sidebar.getChildren().addAll(brand, user);
        sidebar.getChildren().add(nav("Home", new HomePage(app), false));

        if (session.hasRole(Role.GUARDIAN)) {
            section("MY FAMILY");
            sidebar.getChildren().add(nav("Family & children", new FamilyPage(app.getFamilyController()), false));
            sidebar.getChildren().add(nav("Pickup list", new PickupPage(app.getFamilyController()), false));
            sidebar.getChildren().add(nav("Check-in history", new HistoryPage(app.getFamilyController()), false));
        }
        if (session.hasRole(Role.GUARDIAN) || session.hasRole(Role.VOLUNTEER)) {
            if (!session.hasRole(Role.GUARDIAN)) {
                section("MY VOLUNTEERING");
            }
            sidebar.getChildren().add(nav("Volunteering", new VolunteeringPage(app.getOnboardingController()), false));
        }
        if (session.hasRole(Role.VOLUNTEER)) {
            section("SUNDAY OPERATIONS");
            sidebar.getChildren().add(nav("My shift", new ShiftPage(app.getShiftController(), this::onShiftStarted), false));
            sidebar.getChildren().add(nav("Check in", new CheckInPage(app.getCheckInController()), true));
            sidebar.getChildren().add(nav("Check out", new CheckOutPage(app.getCheckOutController(),
                    app.getShiftController()), true));
            sidebar.getChildren().add(nav("Room roster", new RosterPage(app.getRosterController()), true));
            sidebar.getChildren().add(nav("Report incident", new IncidentPage(app.getIncidentController()), true));
        }
        if (session.hasRole(Role.ADMIN)) {
            section("PASTORAL OFFICE");
            sidebar.getChildren().add(nav("Volunteer onboarding",
                    new OnboardingPage(app.getOnboardingController(), app.getAdminController()), false));
            sidebar.getChildren().add(nav("Volunteers", new VolunteersPage(app.getAdminController()), false));
            sidebar.getChildren().add(nav("Family records", new FamilyRecordsPage(app.getFamilyAdminController()), false));
            sidebar.getChildren().add(nav("Services", new ServicesPage(app.getAdminController()), false));
            sidebar.getChildren().add(nav("Reports", new ReportsPage(app.getAdminController()), false));
            sidebar.getChildren().add(nav("Church settings", new ChurchSettingsPage(app.getOnboardingController()), false));
        }
        if (police) {
            section("RECORDS CHECK UNIT");
            sidebar.getChildren().add(nav("Records queue", new RecordsQueuePage(app.getPoliceController()), false));
        }

        Region push = new Region();
        VBox.setVgrow(push, Priority.ALWAYS);
        Button logout = new Button("Sign out");
        logout.getStyleClass().add("logout-button");
        logout.setMaxWidth(Double.MAX_VALUE);
        logout.setOnAction(e -> getScene().setRoot(new LoginView(new AppContext())));
        sidebar.getChildren().addAll(push, logout);
    }

    private void section(String title) {
        sidebar.getChildren().add(Ui.label(title, "nav-section"));
    }

    private ToggleButton nav(String label, Page page, boolean needsShift) {
        ToggleButton b = new ToggleButton(label);
        b.getStyleClass().add("nav-button");
        b.setMaxWidth(Double.MAX_VALUE);
        b.setToggleGroup(navGroup);
        Node view = (Node) page;
        ScrollPane scroll = new ScrollPane(view);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        b.setOnAction(e -> {
            b.setSelected(true); // a selected nav item stays selected when clicked again
            pageTitle.setText(page.getTitle());
            pageSubtitle.setText(page.getSubtitle());
            setCenter(scroll);
            Ui.run(page::refresh);
        });
        if (needsShift) {
            b.setDisable(!session.hasShift());
            shiftGated.add(b);
        }
        return b;
    }

    /** Check-in pages unlock only after the volunteer starts a shift (Check in volunteer precondition). */
    private void onShiftStarted() {
        for (ToggleButton b : shiftGated) {
            b.setDisable(false);
        }
        updateContextChip();
    }

    private void updateContextChip() {
        if (session.hasShift()) {
            String text = session.getCurrentService().getName() + "  |  " + session.getShift().getDuty();
            if (session.getShiftRoom() != null) {
                text += ": " + session.getShiftRoom().getName();
            }
            contextChip.setText(text);
            contextChip.setVisible(true);
        } else {
            contextChip.setText("");
            contextChip.setVisible(false);
        }
    }

    private String rolesText() {
        List<String> names = new ArrayList<>();
        for (Role r : session.getCurrentUser().getRoles()) {
            names.add(r.getDbValue());
        }
        return String.join(" · ", names);
    }
}
