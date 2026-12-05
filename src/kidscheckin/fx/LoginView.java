package kidscheckin.fx;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import kidscheckin.AppContext;

/** Sign-in screen. Parents can also create an account or claim a counter registration here. */
class LoginView extends StackPane {

    private final AppContext app;
    private final TextField username = new TextField();
    private final PasswordField password = new PasswordField();

    LoginView(AppContext app) {
        this.app = app;
        getStyleClass().add("login-root");

        Label mark = new Label("K");
        mark.getStyleClass().add("brand-mark");
        Label title = Ui.label("Kids Check-In", "login-title");
        Label sub = Ui.label("Keeping every child safe from drop-off to pickup.", "muted");

        username.setPromptText("Username");
        password.setPromptText("Password");
        password.setOnAction(e -> signIn());

        Button signIn = Ui.primary("Sign in", this::signIn);
        signIn.setDefaultButton(true);
        signIn.setMaxWidth(Double.MAX_VALUE);

        VBox card = new VBox(mark, title, sub, Ui.label("Username", "field-label"), username,
                Ui.label("Password", "field-label"), password, signIn);
        card.getStyleClass().add("login-card");
        card.setMaxWidth(380);
        card.setMaxHeight(Double.MAX_VALUE);

        Button create = new Button("Create parent account");
        create.getStyleClass().add("link");
        create.setOnAction(e -> new ParentRegistrationDialog(app.getRegistrationController()).open());
        Button claim = new Button("Claim counter registration");
        claim.getStyleClass().add("link");
        claim.setOnAction(e -> new ClaimAccountDialog(app.getRegistrationController()).open());
        HBox links = new HBox(16, create, claim);
        links.setAlignment(Pos.CENTER);

        Label footer = Ui.label("Example Church  |  Metro Police Service records portal (simulated)", "login-footer");

        VBox column = new VBox(18, card, links, footer);
        column.setAlignment(Pos.CENTER);
        column.setMaxWidth(420);
        getChildren().add(column);
        StackPane.setAlignment(column, Pos.CENTER);
    }

    private void signIn() {
        Ui.run(() -> {
            app.getLoginController().login(username.getText(), password.getText().toCharArray());
            getScene().setRoot(new MainView(app));
        });
        password.clear();
    }
}
