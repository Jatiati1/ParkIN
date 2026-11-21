package edu.ttu.parkin.ui;

import edu.ttu.parkin.service.AuthService;
import edu.ttu.parkin.service.FavoritesStore;
import edu.ttu.parkin.service.ParkingService;
import javafx.scene.Parent;
import javafx.scene.layout.StackPane;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.UUID;

/** Owns session navigation; views receive services instead of constructing them. */
public final class AppController {
    private final StackPane root = new StackPane();
    private final ParkingService parking;
    private final AuthService auth;
    private final Path dataDirectory;
    private final Runnable openParkingSite;

    public AppController(ParkingService parking, AuthService auth, Path dataDirectory, Runnable openParkingSite) {
        this.parking = parking;
        this.auth = auth;
        this.dataDirectory = dataDirectory;
        this.openParkingSite = openParkingSite;
        showSignIn();
    }

    public Parent root() {
        return root;
    }

    private void showSignIn() {
        root.getChildren().setAll(new SignInView(email -> {
            String identity = auth.signIn(email);
            // A bounded, stable local filename; this is an identifier, not account security.
            String key = UUID.nameUUIDFromBytes(identity.getBytes(StandardCharsets.UTF_8)).toString();
            FavoritesStore favorites = new FavoritesStore(dataDirectory.resolve(key + ".favorites"));
            root.getChildren().setAll(new DashboardView(parking, identity, favorites, this::showSignIn, openParkingSite));
        }));
    }
}
