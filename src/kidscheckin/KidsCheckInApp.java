package kidscheckin;

import javafx.application.Application;
import kidscheckin.fx.FxApp;

/**
 * Entry point. Set this as the Main Class in NetBeans (Project Properties > Run).
 * It deliberately does NOT extend Application: launching JavaFX from a plain class
 * lets the JavaFX jars run from the classpath without module-path settings.
 */
public class KidsCheckInApp {

    public static void main(String[] args) {
        Application.launch(FxApp.class, args);
    }
}
