package edu.ttu.parkin;

import edu.ttu.parkin.service.DemoAuthService;
import edu.ttu.parkin.service.DemoParkingService;
import edu.ttu.parkin.ui.AppController;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.nio.file.Path;
import java.util.Objects;

/** Composition root: replace the demo services here when connecting a backend. */
public final class ParkInApplication extends Application {
    @Override
    public void start(Stage stage) {
        Path dataDirectory = Path.of(System.getProperty("parkin.dataDir", ".parkin"));
        AppController controller = new AppController(new DemoParkingService(), new DemoAuthService(), dataDirectory,
                () -> getHostServices().showDocument("https://www.depts.ttu.edu/parking/"));
        var desktop = Screen.getPrimary().getVisualBounds();
        Scene scene = new Scene(controller.root(), Math.min(1360, desktop.getWidth() - 24),
                Math.min(850, desktop.getHeight() - 64));
        scene.getStylesheets().add(Objects.requireNonNull(
                getClass().getResource("/edu/ttu/parkin/styles/app.css")).toExternalForm());
        stage.setTitle("ParkIN | Texas Tech Parking");
        stage.setMinWidth(600);
        stage.setMinHeight(600);
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
