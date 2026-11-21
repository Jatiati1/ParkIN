package edu.ttu.parkin.ui;

import edu.ttu.parkin.service.DemoAuthService;
import edu.ttu.parkin.service.DemoParkingService;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.chart.AreaChart;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.TextField;
import javafx.scene.image.WritableImage;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/** Opt-in real JavaFX scene test. Requires an interactive desktop, no TestFX dependency. */
@EnabledIfSystemProperty(named = "parkin.uiTest", matches = "true")
class DesktopSmokeTest {
    @TempDir Path storage;
    private static Stage stage;
    private static Scene scene;

    @BeforeAll
    static void startToolkit() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        Platform.startup(() -> {
            Platform.setImplicitExit(false);
            started.countDown();
        });
        assertTrue(started.await(10, TimeUnit.SECONDS), "JavaFX toolkit did not start");
    }

    @AfterAll
    static void stopToolkit() throws Exception {
        onFx(() -> {
            if (stage != null) stage.close();
            return null;
        });
        Platform.exit();
    }

    @Test
    void completesParkingWorkflowAndRetainsSavedLotsAcrossSessions() throws Exception {
        CountDownLatch compactLayout = new CountDownLatch(1);
        onFx(() -> {
            DemoParkingService parking = new DemoParkingService(Clock.fixed(
                    Instant.parse("2026-11-17T18:00:00Z"), ZoneId.of("America/Chicago")));
            java.util.concurrent.atomic.AtomicBoolean siteOpened = new java.util.concurrent.atomic.AtomicBoolean();
            AppController controller = new AppController(parking, new DemoAuthService(), storage,
                    () -> siteOpened.set(true));
            scene = new Scene(controller.root(), 1360, 850);
            scene.getStylesheets().add(Objects.requireNonNull(getClass().getResource(
                    "/edu/ttu/parkin/styles/app.css")).toExternalForm());
            stage = new Stage();
            stage.setTitle("ParkIN — UI verification");
            stage.setScene(scene);
            stage.show();
            snapshot("01-sign-in");

            click("account-create-link");
            assertFalse(node("sign-in-feedback", Label.class).getText().isBlank());
            click("account-recovery-link");
            assertNotNull(scene.lookup("#sign-in-view"));
            click("sign-in-button");
            assertFalse(node("sign-in-error", Label.class).getText().isBlank());
            node("email-field", TextField.class).setText("student@example.com");
            click("sign-in-button");
            assertFalse(node("sign-in-error", Label.class).getText().isBlank());
            assertNotNull(scene.lookup("#sign-in-view"));
            node("email-field", TextField.class).setText("some.user@ttu.edu");
            click("sign-in-button");
            assertNotNull(scene.lookup("#dashboard-view"));
            assertEquals("Select Your Permit", node("sheet-toggle", Button.class).getText());
            assertTrue(node("pin-Z1", Button.class).isVisible());
            assertMapTargetAboveDock("pin-Z2");
            snapshot("02-campus-map");

            click("sheet-toggle");
            assertNotNull(scene.lookup("#permit-RESIDENCE"));
            assertNotNull(scene.lookup("#permit-SATELLITE"));
            assertNotNull(scene.lookup("#permit-PARK_PAY"));
            snapshot("02b-permit-picker");
            click("parking-site-link");
            assertTrue(siteOpened.get());
            click("permit-COMMUTER_NORTH");
            assertEquals("Select Your Lot", node("sheet-toggle", Button.class).getText());
            assertTrue(node("pin-C4", Button.class).isVisible());
            assertTrue(node("pin-Z1", Button.class).isVisible());
            assertTrue(node("pin-Z1", Button.class).isDisabled());
            snapshot("02c-commuter-lots");
            click("pin-C1");
            assertEquals("112", node("available-count", Label.class).getText());
            assertEquals("68", node("occupied-count", Label.class).getText());
            snapshot("02e-lot-C1");
            click("close-detail-button");
            click("pin-C3");
            assertEquals("143", node("available-count", Label.class).getText());
            assertEquals("37", node("occupied-count", Label.class).getText());
            snapshot("02d-lot-C3");
            Button refresh = node("refresh-button", Button.class);
            refresh.requestFocus();
            for (int i = 0; i < 3; i++) {
                refresh.fire();
                layout();
                assertSame(refresh, node("refresh-button", Button.class));
                assertSame(refresh, scene.getFocusOwner(), "Refresh must retain keyboard focus");
                assertSelectionOutline("pin-C3");
                assertEquals("Commuter Lot C3", node("detail-title", Label.class).getText());
                assertEquals(Integer.toString(parking.availability("C3").available()),
                        node("available-count", Label.class).getText());
            }
            assertNotEquals("143", node("available-count", Label.class).getText());
            snapshot("02f-C3-after-refresh");
            click("close-detail-button");
            assertSelectionOutline();
            click("pin-C4");
            assertSelectionOutline("pin-C4");
            assertEquals("0", node("available-count", Label.class).getText());
            assertEquals("180", node("occupied-count", Label.class).getText());
            @SuppressWarnings("unchecked")
            AreaChart<Number, Number> chart = node("occupancy-chart", AreaChart.class);
            assertEquals(30, chart.getData().getFirst().getData().size());
            snapshot("03-full-lot-C4");

            click("save-lot-button");
            click("refresh-button");
            assertEquals("0", node("available-count", Label.class).getText());
            click("alternative-button");
            assertTrue(node("detail-title", Label.class).getText().contains("C3"));
            assertTrue(Integer.parseInt(node("available-count", Label.class).getText()) > 0);

            click("nav-saved");
            assertNotNull(scene.lookup("#lot-card-C4"));
            assertNull(scene.lookup("#lot-card-C3"));
            click("lot-card-C4");
            click("nav-info");
            assertNotNull(scene.lookup("#information-view"));
            snapshot("05-information");
            assertTrue(node("info-events", Button.class).getHeight() <= 100);
            assertTrue(node("info-events", Button.class).getBoundsInParent().getMinX()
                    > node("info-parking-rules", Button.class).getBoundsInParent().getMinX());
            click("info-faqs");
            assertTrue(node("information-scroll", javafx.scene.control.ScrollPane.class).getVvalue() > 0);
            click("info-choose-permit");
            assertNotNull(scene.lookup("#permit-COMMUTER_NORTH"));
            click("nav-map");
            assertEquals("Select Your Lot", node("sheet-toggle", Button.class).getText());
            click("sheet-toggle");
            click("change-permit");
            click("permit-RESIDENCE");
            click("sheet-toggle");
            TextField search = node("lot-search", TextField.class);
            search.setText("Murray");
            assertNotNull(scene.lookup("#lot-card-Z1"));
            assertNull(scene.lookup("#lot-card-C1"));
            search.setText("no matching landmark");
            assertNull(scene.lookup("#lot-card-Z1"));
            search.clear();

            node("profile-menu", MenuButton.class).getItems().get(1).fire();
            assertNotNull(scene.lookup("#sign-in-view"));
            node("email-field", TextField.class).setText("Some.User@TTU.EDU");
            click("sign-in-button");
            click("nav-saved");
            assertNotNull(scene.lookup("#lot-card-C4"), "Bookmark must persist across sessions");
            click("lot-card-C4");
            click("save-lot-button");
            assertNull(scene.lookup("#lot-card-C4"), "Removing a saved lot must update the list");
            assertNull(scene.lookup("#lot-detail"));

            click("nav-map");
            click("pin-C4");
            Runnable resized = () -> {
                if (scene.getWidth() < 1100 && scene.getHeight() < 750) compactLayout.countDown();
            };
            scene.widthProperty().addListener((observable, before, after) -> resized.run());
            scene.heightProperty().addListener((observable, before, after) -> resized.run());
            stage.setWidth(1080);
            stage.setHeight(740);
            return null;
        });
        assertTrue(compactLayout.await(10, TimeUnit.SECONDS), "Window did not resize");
        onFx(() -> {
            snapshot("04-compact-layout");
            assertTrue(scene.getWidth() < 1100 && scene.getHeight() < 750);
            Parent detail = node("lot-detail", Parent.class);
            var bounds = detail.localToScene(detail.getLayoutBounds());
            assertTrue(bounds.getWidth() >= 450 && bounds.getWidth() <= 550);
            assertTrue(bounds.getMinY() > 100, "The sheet should leave the map visible above it");
            assertTrue(bounds.getMaxY() < scene.getHeight(), "The sheet should fit above navigation");
            assertMapTargetAboveDock("pin-C3");
            assertMapTargetAboveDock("pin-C4");
            return null;
        });
    }

    private static void click(String id) {
        ButtonBase button = node(id, ButtonBase.class);
        assertFalse(button.isDisabled(), "Disabled control #" + id);
        button.fire();
        layout();
    }

    private static void assertMapTargetAboveDock(String id) {
        Node pin = node(id, Button.class);
        Node dock = node("parking-dock", Parent.class);
        assertFalse(pin.localToScene(pin.getLayoutBounds()).intersects(dock.localToScene(dock.getLayoutBounds())),
                "The bottom panel must leave " + id + " clickable");
    }

    private static void assertSelectionOutline(String... expectedIds) {
        layout();
        var outlined = scene.getRoot().lookupAll(".map-pin").stream()
                .map(Button.class::cast)
                .filter(pin -> pin.getBorder().getStrokes().stream()
                        .anyMatch(stroke -> javafx.scene.paint.Color.web("#353188").equals(stroke.getTopStroke())))
                .map(Node::getId).collect(java.util.stream.Collectors.toSet());
        assertEquals(java.util.Set.of(expectedIds), outlined, "Map selection outline");
    }

    private static <T extends Node> T node(String id, Class<T> type) {
        layout();
        Node result = scene.lookup("#" + id);
        assertNotNull(result, "Expected visible scene node #" + id);
        return type.cast(result);
    }

    private static void layout() {
        scene.getRoot().applyCss();
        scene.getRoot().layout();
    }

    private static void snapshot(String name) throws Exception {
        layout();
        WritableImage image = scene.snapshot(null);
        int width = (int) image.getWidth();
        int height = (int) image.getHeight();
        BufferedImage png = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        int[] pixels = ((java.awt.image.DataBufferInt) png.getRaster().getDataBuffer()).getData();
        image.getPixelReader().getPixels(0, 0, width, height,
                javafx.scene.image.PixelFormat.getIntArgbInstance(), pixels, 0, width);
        Path directory = Path.of("target", "screenshots");
        Files.createDirectories(directory);
        ImageIO.write(png, "png", directory.resolve(name + ".png").toFile());
    }

    private static <T> T onFx(Callable<T> work) throws Exception {
        FutureTask<T> task = new FutureTask<>(work);
        Platform.runLater(task);
        return task.get(30, TimeUnit.SECONDS);
    }
}
