package edu.ttu.parkin.ui;

import edu.ttu.parkin.model.LotAvailability;
import edu.ttu.parkin.model.ParkingLot;
import edu.ttu.parkin.model.PermitType;
import edu.ttu.parkin.service.FavoritesStore;
import edu.ttu.parkin.service.ParkingService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import javafx.scene.shape.Circle;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

import java.io.IOException;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Full-window campus map with the Figma picker, lot sheet, and bottom navigation. */
public final class DashboardView extends StackPane {
    private enum Screen { HOME, SAVED, INFO }
    private enum Sheet { COLLAPSED, PERMITS, LOTS, DETAIL }

    private final ParkingService parking;
    private final FavoritesStore store;
    private final String email;
    private final Runnable signOut;
    private final Runnable openParkingSite;
    private final Set<String> favorites = new LinkedHashSet<>();
    private final Map<String, LotAvailability> availability = new LinkedHashMap<>();
    private final CampusMapView map;
    private final StackPane mapLayer;
    private final VBox dock = new VBox(8);
    private final Label legend = Ui.label("Green badge = Spaces available\nRed badge = Full", "map-key");
    private final Label feedback = Ui.wrapped("", "dock-feedback");
    private final Set<String> allIds;
    private Screen screen = Screen.HOME;
    private Sheet sheet = Sheet.COLLAPSED;
    private PermitType permit;
    private ParkingLot selectedLot;
    private LotDetailView detailView;
    private String query = "";

    public DashboardView(ParkingService parking, String email, FavoritesStore store, Runnable signOut,
                         Runnable openParkingSite) {
        this.parking = parking;
        this.email = email;
        this.store = store;
        this.signOut = signOut;
        this.openParkingSite = openParkingSite;
        allIds = parking.lots().stream().map(ParkingLot::id).collect(Collectors.toUnmodifiableSet());
        reloadAvailability();
        try {
            favorites.addAll(store.load());
        } catch (IOException exception) {
            feedback.setText("Saved lots could not be read from the local data folder.");
        }
        setId("dashboard-view");
        map = new CampusMapView(parking.lots(), this::selectLot);
        Node logo = Ui.parkinBadge(false);
        VBox corner = new VBox(12, logo, legend);
        corner.setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
        corner.setMouseTransparent(true);
        MenuButton profile = profileMenu();
        mapLayer = new StackPane(map, corner, profile);
        StackPane.setAlignment(corner, Pos.TOP_LEFT);
        StackPane.setMargin(corner, new Insets(20));
        StackPane.setAlignment(profile, Pos.TOP_RIGHT);
        StackPane.setMargin(profile, new Insets(28));
        map.setOnScroll(event -> {
            if (event.getDeltaY() > 0) map.zoomIn();
            if (event.getDeltaY() < 0) map.zoomOut();
            event.consume();
        });
        MenuItem resetZoom = new MenuItem("Reset map zoom");
        resetZoom.setOnAction(event -> map.resetView());
        ContextMenu mapMenu = new ContextMenu(resetZoom);
        map.setOnContextMenuRequested(event -> mapMenu.show(map, event.getScreenX(), event.getScreenY()));
        dock.setId("parking-dock");
        dock.getStyleClass().add("parking-dock");
        dock.setMaxWidth(510);
        dock.setMaxHeight(USE_PREF_SIZE);
        dock.heightProperty().addListener((obs, oldHeight, newHeight) ->
                map.setDockClearance(newHeight.doubleValue() + 16));
        StackPane.setAlignment(dock, Pos.BOTTOM_CENTER);
        StackPane.setMargin(dock, new Insets(16));
        getChildren().addAll(mapLayer, dock);
        setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ESCAPE && (sheet != Sheet.COLLAPSED || screen != Screen.HOME)) {
                if (sheet == Sheet.DETAIL) closeDetails();
                else navigate(Screen.HOME);
                event.consume();
            }
        });
        render();
    }

    private MenuButton profileMenu() {
        MenuItem identity = new MenuItem(email);
        identity.setDisable(true);
        MenuItem exit = new MenuItem("Sign out");
        exit.setId("sign-out-item");
        exit.setOnAction(event -> signOut.run());
        MenuButton profile = new MenuButton("", Ui.icon("profile"), identity, exit);
        profile.setId("profile-menu");
        profile.getStyleClass().add("profile-avatar");
        profile.setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
        profile.setAccessibleText("Account for " + email);
        profile.setTooltip(new Tooltip("Account and sign out"));
        return profile;
    }

    private void navigate(Screen target) {
        screen = target;
        sheet = target == Screen.SAVED ? Sheet.LOTS : Sheet.COLLAPSED;
        selectedLot = null;
        query = "";
        feedback.setText("");
        if (target == Screen.INFO) {
            getChildren().setAll(new InformationView(profileMenu(), this::openPermitPicker, openParkingSite), dock);
        } else if (!getChildren().contains(mapLayer)) {
            getChildren().setAll(mapLayer, dock);
        }
        render();
    }

    private void openPermitPicker() {
        navigate(Screen.HOME);
        sheet = Sheet.PERMITS;
        render();
    }

    private void render() {
        updateMap();
        dock.getChildren().clear();
        detailView = null;
        dock.getStyleClass().remove("dock-with-detail");
        if (sheet == Sheet.DETAIL) {
            dock.getStyleClass().add("dock-with-detail");
            detailView = new LotDetailView(selectedLot, availability.get(selectedLot.id()),
                    favorites.contains(selectedLot.id()), this::closeDetails, this::toggleFavorite,
                    this::refreshParking, this::findAlternative);
            dock.getChildren().add(detailView);
        } else {
            dock.getChildren().add(sheetButton());
            if (sheet == Sheet.PERMITS) dock.getChildren().add(permitPicker());
            if (sheet == Sheet.LOTS) dock.getChildren().add(lotPicker());
        }
        if (!feedback.getText().isBlank()) dock.getChildren().add(feedback);
        HBox navigation = new HBox(8, nav("Home", "home", "nav-map", Screen.HOME),
                nav("Saved lots", "bookmark", "nav-saved", Screen.SAVED),
                nav("Information", "info", "nav-info", Screen.INFO));
        navigation.getStyleClass().add("dock-navigation");
        dock.getChildren().add(navigation);
    }

    private Button sheetButton() {
        boolean choosingPermit = screen == Screen.INFO || sheet == Sheet.PERMITS || permit == null;
        String title = screen == Screen.SAVED ? "Saved Lots" : choosingPermit ? "Select Your Permit" : "Select Your Lot";
        Button button = Ui.button(title, "dock-trigger", () -> {
            if (screen == Screen.INFO) { openPermitPicker(); return; }
            feedback.setText("");
            query = "";
            if (sheet != Sheet.COLLAPSED) sheet = Sheet.COLLAPSED;
            else if (screen == Screen.SAVED || permit != null) sheet = Sheet.LOTS;
            else sheet = Sheet.PERMITS;
            render();
        });
        if (choosingPermit && screen != Screen.SAVED) {
            Node glass = Ui.icon("search");
            glass.setScaleX(1.35);
            glass.setScaleY(1.35);
            button.setGraphic(glass);
        } else {
            button.getStyleClass().add("lot-trigger");
        }
        button.setMaxWidth(Double.MAX_VALUE);
        button.setId("sheet-toggle");
        return button;
    }

    private Button nav(String name, String icon, String id, Screen target) {
        Node glyph = Ui.icon(icon);
        glyph.setScaleX(1.25);
        glyph.setScaleY(1.25);
        StackPane emblem = new StackPane(glyph);
        if (target == Screen.HOME) {
            Circle circle = new Circle(17);
            circle.getStyleClass().add("home-circle");
            emblem.getChildren().add(0, circle);
        }
        Button button = Ui.button("", "dock-nav", () -> navigate(target));
        button.setId(id);
        button.setGraphic(emblem);
        button.getStyleClass().add("nav-" + icon);
        button.setAccessibleText(name);
        button.setTooltip(new Tooltip(name));
        button.setPrefWidth(1);
        button.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(button, Priority.ALWAYS);
        return button;
    }

    private VBox permitPicker() {
        VBox panel = new VBox(5);
        panel.getStyleClass().add("picker-panel");
        for (PermitType type : PermitType.values()) {
            String suffix = switch (type) {
                case COMMUTER_NORTH -> "123";
                case RESIDENCE -> "lot";
                default -> "";
            };
            Text main = new Text(type.code());
            Text small = new Text(suffix);
            main.getStyleClass().add("permit-letter");
            small.getStyleClass().add("permit-suffix");
            TextFlow letters = new TextFlow(main, small);
            letters.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
            StackPane badge = new StackPane(letters);
            badge.getStyleClass().add("permit-code");
            Button row = Ui.button(type.displayName(), "permit-row", () -> {
                permit = type;
                sheet = Sheet.COLLAPSED;
                query = "";
                map.resetView();
                render();
            });
            row.setId("permit-" + type.name());
            row.setGraphic(badge);
            row.setMaxWidth(Double.MAX_VALUE);
            panel.getChildren().add(row);
        }
        Hyperlink site = new Hyperlink("https://www.depts.ttu.edu/parking/");
        site.setId("parking-site-link");
        site.getStyleClass().add("sheet-link");
        site.setOnAction(event -> openParkingSite.run());
        VBox reference = new VBox(Ui.label("For additional information on ePermits, go to:", "permit-reference"), site);
        reference.setAlignment(Pos.CENTER);
        panel.getChildren().add(reference);
        return panel;
    }

    private VBox lotPicker() {
        VBox panel = new VBox(7);
        panel.getStyleClass().add("picker-panel");
        TextField search = new TextField(query);
        search.setPromptText("Search by lot or landmark");
        search.setAccessibleText("Search by lot or landmark");
        search.setId("lot-search");
        VBox results = new VBox(4);
        ScrollPane scroll = new ScrollPane(results);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("lot-scroll");
        Runnable filter = () -> {
            List<ParkingLot> visible = listedLots();
            results.getChildren().clear();
            if (visible.isEmpty()) {
                String message = screen == Screen.SAVED && favorites.isEmpty()
                        ? "Open a lot and choose Save lot to keep it here." : "No matching lots.";
                results.getChildren().add(Ui.wrapped(message, "picker-empty"));
            }
            for (ParkingLot lot : visible) {
                LotAvailability snapshot = availability.get(lot.id());
                String count = snapshot.isFull() ? "Full" : snapshot.available() + " available";
                Button row = Ui.button(lot.name() + "   ·   " + count, "lot-row", () -> selectLot(lot));
                row.setId("lot-card-" + lot.id());
                row.setMaxWidth(Double.MAX_VALUE);
                row.setTooltip(new Tooltip(lot.landmark() + " · " + lot.walkMinutes() + " min walk (demo)"));
                results.getChildren().add(row);
            }
            scroll.setPrefViewportHeight(Math.min(160, 42 * Math.max(1, visible.size())));
        };
        search.textProperty().addListener((obs, oldText, value) -> {
            query = value;
            filter.run();
            updateMap();
        });
        filter.run();
        panel.getChildren().addAll(search, scroll);
        if (screen == Screen.HOME) {
            Button change = Ui.button("Change permit", "sheet-link", this::openPermitPicker);
            change.setId("change-permit");
            panel.getChildren().add(change);
        }
        return panel;
    }

    private List<ParkingLot> listedLots() {
        return parking.findLots(screen == Screen.SAVED ? null : permit, query).stream()
                .filter(lot -> screen != Screen.SAVED || favorites.contains(lot.id())).toList();
    }

    private void updateMap() {
        if (screen == Screen.INFO) return;
        Set<String> visible = allIds;
        if (screen == Screen.SAVED || (sheet == Sheet.LOTS && !query.isBlank())) {
            visible = listedLots().stream().map(ParkingLot::id).collect(Collectors.toSet());
        }
        map.setVisibleLots(visible);
        map.update(screen == Screen.SAVED ? null : permit,
                selectedLot == null ? null : selectedLot.id(), availability);
        legend.setVisible(screen == Screen.HOME && permit != null && sheet != Sheet.DETAIL);
        legend.setManaged(legend.isVisible());
    }

    private void selectLot(ParkingLot lot) {
        if (screen == Screen.HOME) permit = lot.permit();
        selectedLot = lot;
        sheet = Sheet.DETAIL;
        feedback.setText("");
        render();
    }

    private void closeDetails() {
        selectedLot = null;
        sheet = screen == Screen.SAVED ? Sheet.LOTS : Sheet.COLLAPSED;
        feedback.setText("");
        render();
    }

    private void reloadAvailability() {
        for (ParkingLot lot : parking.lots()) availability.put(lot.id(), parking.availability(lot.id()));
    }

    private void refreshParking() {
        parking.refresh();
        reloadAvailability();
        updateMap();
        detailView.updateAvailability(availability.get(selectedLot.id()));
    }

    private void toggleFavorite() {
        String id = selectedLot.id();
        Set<String> changed = new LinkedHashSet<>(favorites);
        boolean removed = changed.remove(id);
        if (!removed) changed.add(id);
        try {
            store.save(changed);
            favorites.clear();
            favorites.addAll(changed);
            if (removed && screen == Screen.SAVED) { closeDetails(); return; }
        } catch (IOException ex) {
            feedback.setText("Could not save this change to the local data folder.");
        }
        render();
    }

    private void findAlternative() {
        ParkingLot current = selectedLot;
        parking.lots().stream().filter(lot -> lot.permit() == current.permit()
                        && !lot.id().equals(current.id()) && !availability.get(lot.id()).isFull())
                .min(Comparator.comparingDouble(lot -> Math.hypot(lot.mapX() - current.mapX(),
                        lot.mapY() - current.mapY())))
                .ifPresentOrElse(lot -> {
                    screen = Screen.HOME;
                    query = "";
                    selectLot(lot);
                }, () -> { feedback.setText("All lots for this permit are full."); render(); });
    }
}
