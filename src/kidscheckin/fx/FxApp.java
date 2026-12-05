package kidscheckin.fx;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
import kidscheckin.AppContext;
import kidscheckin.db.DatabaseConnection;

/** JavaFX application: one window whose root switches between login and the main shell. */
public class FxApp extends Application {

    @Override
    public void start(Stage stage) {
        Ui.setOwner(stage);
        Scene scene = new Scene(new LoginView(new AppContext()), 1240, 780);
        scene.getStylesheets().add(Ui.CSS);
        stage.setTitle("Kids Check-In");
        stage.setMinWidth(1080);
        stage.setMinHeight(700);
        stage.setScene(scene);
        stage.show();
    }

    @Override
    public void stop() {
        DatabaseConnection.getInstance().close();
    }
}
