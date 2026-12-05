package kidscheckin.fx;

import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import kidscheckin.AppContext;
import kidscheckin.model.enums.Role;
import kidscheckin.service.Session;

/** Welcome page: what this person can do, based on their roles. */
class HomePage extends VBox implements Page {

    private final Session session;
    private final FlowPane cards = new FlowPane(16, 16);

    HomePage(AppContext app) {
        this.session = app.getSession();
        getStyleClass().add("page");
        getChildren().addAll(cards);
    }

    @Override
    public String getTitle() {
        return "Welcome, " + session.getCurrentUser().getFirstName();
    }

    @Override
    public String getSubtitle() {
        return "Choose a task from the menu on the left.";
    }

    @Override
    public void refresh() {
        cards.getChildren().clear();
        if (session.hasRole(Role.GUARDIAN)) {
            add("My family", "Keep your children's care information current, manage who may pick them up, "
                    + "and see your check-in history.");
        }
        if (session.hasRole(Role.VOLUNTEER)) {
            add("Sunday operations", session.getCurrentUser().isApprovedVolunteer()
                    ? "Start your shift under My shift to unlock check-in, check-out, the room roster and incident reports."
                    : "Your clearance is not approved yet. Follow your steps under Volunteering.");
        }
        if (session.hasRole(Role.GUARDIAN) || session.hasRole(Role.VOLUNTEER)) {
            add("Volunteering", "Apply to serve, submit your police check, share your result with the church, "
                    + "and confirm your interview.");
        }
        if (session.hasRole(Role.ADMIN)) {
            add("Pastoral office", "Review applications and onboard volunteers, manage family records, "
                    + "schedule services and run safety reports.");
        }
        if (session.hasRole(Role.POLICE_SUPERVISOR)) {
            add("Records supervisor", "Assign vulnerable sector checks to clerks, release completed results "
                    + "to applicants, and process disclosures to organizations.");
        }
        if (session.hasRole(Role.POLICE_CLERK)) {
            add("Records clerk", "Complete the checks assigned to you and process disclosure consents.");
        }
    }

    private void add(String title, String text) {
        VBox card = Ui.card(title, null, Ui.label(text, "muted"));
        card.setPrefWidth(320);
        card.setMinHeight(130);
        cards.getChildren().add(card);
    }
}
