package edu.ttu.parkin.ui;

import edu.ttu.parkin.model.LotAvailability;
import edu.ttu.parkin.model.ParkingLot;
import edu.ttu.parkin.model.PermitType;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.text.Font;
import javafx.scene.text.FontPosture;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

/**
 * An offline, illustrative campus map. Coordinates and road geometry are schematic,
 * not suitable for navigation. Replace this view when integrating a real map provider.
 * Canvas draws the scenery; ordinary JavaFX buttons keep every lot keyboard accessible.
 */
public final class CampusMapView extends Region {
    private static final PseudoClass SELECTED = PseudoClass.getPseudoClass("selected");
    private static final double WORLD_WIDTH = 1000;
    private static final double WORLD_HEIGHT = 760;
    private static final double PIN_WIDTH = 48;
    private static final double PIN_HEIGHT = 56;
    private static final Color BACKGROUND = Color.web("#f7f7f7");
    private static final Color BUILDING = Color.web("#eeeeee");
    private static final Color BUILDING_EDGE = Color.web("#e6e6e6");
    private static final Color LABEL = Color.web("#a8a8a8");
    private static final Color BLUE = Color.web("#343188");
    private static final Color GREEN = Color.web("#51c52a");
    private static final Color RED = Color.web("#ff3549");

    private final Canvas scenery = new Canvas();
    private final Pane pinLayer = new Pane();
    private final List<ParkingLot> lots;
    private final Map<String, Pin> pins = new HashMap<>();
    private final Rectangle viewportClip = new Rectangle();
    private Set<String> visibleIds;
    private PermitType selectedPermit;
    private String selectedLotId;
    private double zoom = 1;
    private double dockClearance;

    /** The bottom sheet height varies with the window, font metrics and selected lot. */
    public void setDockClearance(double pixels) {
        dockClearance = pixels;
        requestLayout();
    }

    public CampusMapView(List<ParkingLot> lots, Consumer<ParkingLot> onSelect) {
        this.lots = List.copyOf(Objects.requireNonNull(lots));
        Objects.requireNonNull(onSelect);
        visibleIds = new HashSet<>();
        setMinSize(220, 220);
        setPrefSize(900, 680);
        getStyleClass().add("campus-map");
        setAccessibleText("Illustrative Texas Tech campus parking map. Select a parking pin to open lot details. Choose an ePermit to highlight eligible lots.");
        scenery.setManaged(false);
        pinLayer.setManaged(false);
        pinLayer.setPickOnBounds(false);
        getChildren().addAll(scenery, pinLayer);
        setClip(viewportClip);
        for (ParkingLot lot : lots) {
            Pin pin = new Pin(lot);
            pin.button.setOnAction(event -> onSelect.accept(lot));
            pins.put(lot.id(), pin);
            visibleIds.add(lot.id());
            pinLayer.getChildren().add(pin.button);
        }
    }

    /** Update eligibility, the selected lot, and the latest occupancy snapshot. */
    public void update(PermitType selectedPermit, String selectedLotId,
                       Map<String, LotAvailability> availability) {
        this.selectedPermit = selectedPermit;
        this.selectedLotId = selectedLotId;
        for (ParkingLot lot : lots) {
            Pin pin = pins.get(lot.id());
            boolean eligible = selectedPermit != null && lot.permit() == selectedPermit;
            pin.button.pseudoClassStateChanged(SELECTED, lot.id().equals(selectedLotId));
            pin.update(availability.get(lot.id()), eligible,
                    selectedPermit == null || eligible);
        }
        requestLayout();
    }

    /** Filter the visible map buttons to match the permit/search/saved list. */
    public void setVisibleLots(Set<String> ids) {
        visibleIds = Set.copyOf(ids);
        pins.forEach((id, pin) -> pin.button.setVisible(visibleIds.contains(id)));
        requestLayout();
    }

    public void zoomIn() {
        zoom = Math.min(1.7, zoom + 0.175);
        requestLayout();
    }

    public void zoomOut() {
        zoom = Math.max(1, zoom - 0.175);
        requestLayout();
    }

    public void resetView() {
        zoom = 1;
        requestLayout();
    }

    @Override
    protected void layoutChildren() {
        double width = getWidth();
        double height = getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }
        viewportClip.setWidth(width);
        viewportClip.setHeight(height);
        scenery.setWidth(width);
        scenery.setHeight(height);
        pinLayer.resizeRelocate(0, 0, width, height);
        // Keep building proportions intact. A wide window reveals more surrounding
        // streets rather than stretching the campus or enlarging the map pins.
        double scale = Math.min(height / WORLD_HEIGHT, width / 850.0) * zoom;
        double offsetX = (width - WORLD_WIDTH * scale) / 2;
        double offsetY = (height - WORLD_HEIGHT * scale) / 2
                - height * (selectedLotId == null ? 0.08 : 0.16);
        ParkingLot focusedLot = lots.stream()
                .filter(lot -> lot.id().equals(selectedLotId)).findFirst().orElse(null);
        if (focusedLot != null) {
            double lowestPin = lots.stream().filter(lot -> lot.permit() == focusedLot.permit())
                    .mapToDouble(ParkingLot::mapY).max().orElse(focusedLot.mapY());
            double lowestVisibleY = Math.max(60, height - dockClearance - 32);
            offsetY = Math.min(offsetY, lowestVisibleY - lowestPin * WORLD_HEIGHT * scale);
            double focusedX = offsetX + focusedLot.mapX() * WORLD_WIDTH * scale;
            double visibleX = Math.max(PIN_WIDTH, Math.min(width - PIN_WIDTH, focusedX));
            offsetX += visibleX - focusedX;
        }
        drawMap(width, height, scale, offsetX, offsetY);
        for (ParkingLot lot : lots) {
            Button button = pins.get(lot.id()).button;
            double x = offsetX + lot.mapX() * WORLD_WIDTH * scale;
            double y = offsetY + lot.mapY() * WORLD_HEIGHT * scale;
            button.resizeRelocate(x - PIN_WIDTH / 2, y - 30, PIN_WIDTH, PIN_HEIGHT);
        }
    }

    private void drawMap(double width, double height, double scale, double offsetX, double offsetY) {
        GraphicsContext gc = scenery.getGraphicsContext2D();
        gc.setFill(BACKGROUND);
        gc.fillRect(0, 0, width, height);
        gc.save();
        gc.translate(offsetX, offsetY);
        gc.scale(scale, scale);
        drawNeighborhood(gc);
        drawRoads(gc);
        drawCampusBuildings(gc);
        for (ParkingLot lot : lots) {
            drawLot(gc, lot);
        }
        drawLabels(gc);
        gc.restore();
    }

    private void drawNeighborhood(GraphicsContext gc) {
        // Small, varied footprints continue beyond the campus at desktop aspect
        // ratios. These are hand-drawn schematic blocks, not downloaded map tiles.
        for (int row = -5; row < 19; row++) {
            for (int column = -16; column < 31; column++) {
                double x = 22 + column * 72;
                double y = 12 + row * 59;
                if (x > 120 && x < 1000 && y > 155 && y < 760) continue;
                int variant = Math.floorMod(column * 13 + row * 7, 5);
                building(gc, x, y, 20 + variant * 4, 19 + (variant % 3) * 5, 1);
                building(gc, x + 43, y + 4, 15, 19 + variant * 2, 1);
                if (variant < 2) building(gc, x + 5, y + 33, 25, 10, 1);
                if (variant == 3) building(gc, x + 2, y + 25, 12, 14, 1);
            }
        }
        // Larger north-side blocks and hotel courtyards break up the street grid.
        building(gc, 216, 100, 67, 36, 1);
        building(gc, 225, 87, 12, 20, 1);
        building(gc, 268, 87, 15, 20, 1);
        building(gc, 421, 107, 35, 20, 1);
        building(gc, 471, 105, 28, 24, 1);
        building(gc, 545, 82, 20, 45, 1);
        for (int row = 0; row < 5; row++) {
            double y = 405 + row * 59;
            building(gc, 950, y, 38, 34, 1);
            building(gc, 901, y + 8, 28, 26, 1);
        }
        for (int column = 0; column < 8; column++) {
            double x = 178 + column * 84;
            building(gc, x, 718, 37, 24, 1);
            building(gc, x + 40, 724, 20, 19, 1);
        }
    }

    private void drawRoads(GraphicsContext gc) {
        gc.setLineCap(StrokeLineCap.ROUND);
        // The city streets extend sideways, so a wide desktop shows more map.
        for (int row = -5; row < 19; row++) {
            double y = row * 59 + 60;
            road(gc, 6, -1200, y, 115, y);
            road(gc, 6, 995, y, 2400, y);
            if (y < 160 || y > 760) road(gc, 7, 115, y, 995, y);
        }
        for (int column = -9; column < 17; column++) {
            double x = column * 144 + 13;
            road(gc, 7, x, -600, x, 155);
            road(gc, 7, x, 760, x, 1600);
            if (x < 120 || x > 995) road(gc, 7, x, 155, x, 760);
        }
        road(gc, 8, -1200, 74, 2200, 74);
        road(gc, 10, -1200, 137, 760, 137);
        road(gc, 12, 173, -600, 173, 213);
        road(gc, 11, 348, -600, 348, 205);
        road(gc, 11, 609, -600, 609, 145);

        // A pale, multilane freeway and sweeping interchange match the reference.
        for (int layer = 0; layer < 3; layer++) {
            gc.setStroke(Color.web(layer == 0 ? "#f0f0f0" : layer == 1 ? "#ffffff" : "#f1f1f1"));
            gc.setLineWidth(layer == 0 ? 46 : layer == 1 ? 42 : 3);
            freewayPath(gc);
        }
        gc.save();
        gc.translate(0, -33);
        gc.setStroke(Color.WHITE);
        gc.setLineWidth(8);
        freewayPath(gc);
        gc.restore();
        curvedRoad(gc, 8, -260, 214, 168, 196, 233, 369, 570, 193);
        curvedRoad(gc, 7, -220, 234, 126, 211, 237, 358, 525, 204);
        curvedRoad(gc, 6, 51, 305, 98, 294, 158, 284, 188, 321);
        curvedRoad(gc, 5, 110, 344, 123, 306, 149, 300, 191, 322);

        // Campus roads and pedestrian paths.
        curvedRoad(gc, 15, -350, 693, 186, 511, 373, 405, 524, 269);
        curvedRoad(gc, 13, 137, 659, 285, 495, 568, 461, 849, 395);
        road(gc, 12, 846, 145, 867, 1300);
        road(gc, 10, -1300, 678, 2300, 678);
        road(gc, 9, 742, 464, 742, 1150);
        road(gc, 8, 252, 564, 252, 1200);
        road(gc, 8, 262, 526, 841, 526);
        road(gc, 8, 916, 455, 1500, 455);
        road(gc, 4, 432, 519, 405, 680);
        road(gc, 4, 567, 519, 610, 684);
        road(gc, 4, 432, 581, 739, 581);
        road(gc, 3, 297, 543, 399, 638);
        road(gc, 3, 299, 639, 398, 543);
        road(gc, 3, 612, 703, 706, 590);
        road(gc, 3, 619, 590, 701, 705);
        road(gc, 4, 281, 703, 716, 703);
    }

    private static void freewayPath(GraphicsContext gc) {
        gc.beginPath();
        gc.moveTo(-1300, 840);
        gc.bezierCurveTo(-900, 640, -400, 475, -80, 367);
        gc.bezierCurveTo(255, 244, 617, 170, 1090, 98);
        gc.bezierCurveTo(1400, 50, 1800, -10, 2200, -50);
        gc.stroke();
    }

    private void drawCampusBuildings(GraphicsContext gc) {
        // Arena near the commuter lots.
        gc.setFill(BUILDING);
        gc.setStroke(BUILDING_EDGE);
        gc.setLineWidth(1.3);
        gc.fillOval(440, 337, 143, 115);
        gc.strokeOval(440, 337, 143, 115);
        building(gc, 565, 365, 34, 48, 2);
        building(gc, 426, 362, 22, 47, 2);
        gc.setFill(Color.web("#f3f3f3"));
        gc.fillOval(464, 359, 95, 72);

        // Stadium bowl and central football field.
        gc.setFill(Color.web("#ebebeb"));
        gc.fillRoundRect(832, 184, 144, 182, 64, 64);
        gc.setStroke(BUILDING_EDGE);
        gc.strokeRoundRect(832, 184, 144, 182, 64, 64);
        gc.setFill(Color.web("#f7f7f7"));
        gc.fillRoundRect(852, 205, 104, 139, 45, 45);
        gc.setFill(Color.web("#ededed"));
        gc.fillRect(878, 221, 53, 107);
        gc.setStroke(Color.web("#ffffff"));
        gc.setLineWidth(1.3);
        for (int i = 1; i < 7; i++) {
            gc.strokeLine(879, 221 + i * 15, 930, 221 + i * 15);
        }

        // Baseball diamond; the nearby field is a useful map landmark.
        gc.setFill(Color.web("#efefef"));
        gc.beginPath();
        gc.moveTo(574, 587);
        gc.lineTo(516, 532);
        gc.bezierCurveTo(551, 496, 604, 496, 636, 533);
        gc.closePath();
        gc.fill();
        polygon(gc, "#e8e8e8", "#ffffff", 1.5,
                574, 588, 550, 564, 574, 539, 599, 564);
        building(gc, 510, 585, 30, 15, 2);
        building(gc, 610, 585, 30, 15, 2);

        // Residence halls and the academic blocks south of the athletics district.
        building(gc, 288, 622, 84, 24, 3);
        building(gc, 288, 642, 22, 47, 3);
        building(gc, 350, 642, 22, 47, 3);
        building(gc, 472, 667, 98, 22, 3);
        building(gc, 472, 646, 22, 30, 3);
        building(gc, 548, 646, 22, 30, 3);
        building(gc, 643, 608, 59, 43, 3);
        building(gc, 784, 571, 40, 44, 3);
        building(gc, 776, 659, 48, 37, 3);
        building(gc, 660, 465, 42, 31, 3);
        building(gc, 717, 407, 43, 47, 3);
        building(gc, 363, 487, 27, 32, 2);
        building(gc, 302, 548, 40, 25, 2);
        building(gc, 370, 558, 20, 35, 2);
        building(gc, 290, 485, 26, 26, 1);
        building(gc, 320, 477, 14, 19, 1);
        building(gc, 652, 515, 30, 40, 1);
        building(gc, 692, 533, 16, 22, 1);
        building(gc, 642, 549, 17, 13, 1);
        building(gc, 768, 538, 45, 18, 1);
        building(gc, 415, 642, 22, 41, 1);
        building(gc, 425, 672, 27, 14, 1);
        building(gc, 594, 694, 30, 16, 1);
        building(gc, 639, 687, 20, 28, 1);
        building(gc, 701, 628, 18, 35, 1);
    }

    private void drawLot(GraphicsContext gc, ParkingLot lot) {
        boolean eligible = selectedPermit != null && lot.permit() == selectedPermit;
        String fill = eligible ? "#fff67e" : "#d9d9d9";
        // Each footprint is independent from occupancy: yellow always means eligible.
        double[] outline = switch (lot.id()) {
            case "C1" -> new double[]{579, 218, 788, 169, 793, 287, 737, 305,
                    707, 323, 666, 270, 618, 290};
            case "C3" -> new double[]{397, 291, 454, 254, 497, 302, 440, 339};
            case "C4" -> new double[]{88, 385, 285, 304, 335, 358, 164, 429, 91, 449};
            case "CS" -> new double[]{88, 479, 173, 456, 215, 515, 110, 543};
            case "Z1" -> new double[]{300, 568, 378, 568, 393, 607, 303, 607};
            case "Z2" -> new double[]{500, 613, 594, 613, 600, 650, 504, 650};
            case "PA" -> new double[]{722, 449, 799, 449, 799, 493, 722, 493};
            default -> new double[]{lot.mapX() * WORLD_WIDTH - 34, lot.mapY() * WORLD_HEIGHT - 24,
                    lot.mapX() * WORLD_WIDTH + 34, lot.mapY() * WORLD_HEIGHT - 24,
                    lot.mapX() * WORLD_WIDTH + 34, lot.mapY() * WORLD_HEIGHT + 24,
                    lot.mapX() * WORLD_WIDTH - 34, lot.mapY() * WORLD_HEIGHT + 24};
        };
        polygon(gc, fill, null, 0, outline);
    }

    private void drawLabels(GraphicsContext gc) {
        mapText(gc, "2nd Pl", 438, 67, 11, 0);
        mapText(gc, "3rd Pl", 250, 130, 11, 0);
        mapText(gc, "4th St", 676, 121, 12, -10);
        mapText(gc, "Detroit Ave", 337, 70, 11, 90);
        mapText(gc, "Elgin Ave", 160, 63, 11, 90);
        mapText(gc, "Boston Ave", 835, 84, 11, 90);
        mapText(gc, "Marsha Sharp Fwy", 477, 225, 14, -15);
        mapText(gc, "Flint Ave", 214, 486, 12, -32);
        mapText(gc, "Dr of Champions", 488, 480, 12, -11);
        mapText(gc, "Boston Ave", 854, 599, 12, -90);
        mapText(gc, "7th St", 665, 519, 11, 0);
        mapText(gc, "15th St", 344, 672, 11, 0);
        mapText(gc, "Hampton Inn & Suites", 205, 161, 11, 0);
        mapText(gc, "Lubbock University", 214, 174, 11, 0);
        mapText(gc, "The Roof", 922, 153, 11, 0);
        mapText(gc, "United Supermarkets", 460, 381, 10, 0);
        mapText(gc, "Arena", 497, 394, 10, 0);
        mapText(gc, "Jones AT&T Stadium", 848, 383, 11, 0);
        mapText(gc, "Dan Law Field at", 530, 608, 11, 0);
        mapText(gc, "Rip Griffin Park", 533, 622, 11, 0);
        mapText(gc, "Murray Residence Hall", 279, 704, 11, 0);
        mapText(gc, "Blarney Stone", 664, 715, 11, 0);
        mapText(gc, "University Ave", 1058, 568, 11, -90);
        mapText(gc, "6th St", -66, 411, 11, 0);
        mapText(gc, "8th St", 1137, 530, 11, 0);
    }

    private static void building(GraphicsContext gc, double x, double y,
                                 double width, double height, double radius) {
        gc.setFill(BUILDING);
        gc.setStroke(BUILDING_EDGE);
        gc.setLineWidth(0.8);
        gc.fillRoundRect(x, y, width, height, radius, radius);
        gc.strokeRoundRect(x, y, width, height, radius, radius);
    }

    private static void road(GraphicsContext gc, double width, double x1,
                             double y1, double x2, double y2) {
        gc.setStroke(Color.web("#efefef"));
        gc.setLineWidth(width + 3);
        gc.strokeLine(x1, y1, x2, y2);
        gc.setStroke(Color.WHITE);
        gc.setLineWidth(width);
        gc.strokeLine(x1, y1, x2, y2);
    }

    private static void curvedRoad(GraphicsContext gc, double width,
                                   double x1, double y1, double cx1, double cy1,
                                   double cx2, double cy2, double x2, double y2) {
        for (int layer = 0; layer < 2; layer++) {
            gc.setStroke(Color.web(layer == 0 ? "#efefef" : "#ffffff"));
            gc.setLineWidth(width + (layer == 0 ? 3 : 0));
            gc.beginPath();
            gc.moveTo(x1, y1);
            gc.bezierCurveTo(cx1, cy1, cx2, cy2, x2, y2);
            gc.stroke();
        }
    }

    private static void polygon(GraphicsContext gc, String fill, String stroke,
                                double strokeWidth, double... coordinates) {
        double[] xs = new double[coordinates.length / 2];
        double[] ys = new double[coordinates.length / 2];
        for (int i = 0; i < xs.length; i++) {
            xs[i] = coordinates[i * 2];
            ys[i] = coordinates[i * 2 + 1];
        }
        gc.setFill(Color.web(fill));
        gc.fillPolygon(xs, ys, xs.length);
        if (stroke != null) {
            gc.setStroke(Color.web(stroke));
            gc.setLineWidth(strokeWidth);
            gc.strokePolygon(xs, ys, xs.length);
        }
    }

    private static void mapText(GraphicsContext gc, String text, double x,
                                double y, double size, double angle) {
        gc.save();
        gc.translate(x, y);
        gc.rotate(angle);
        gc.setFill(LABEL);
        gc.setFont(Font.font("Arial", FontPosture.ITALIC, size));
        gc.fillText(text, 0, 0);
        gc.restore();
    }

    private static final class Pin {
        private final Button button = new Button();
        private final Label badge = new Label();
        private final SVGPath statusHalf = new SVGPath();
        private final Tooltip tooltip = new Tooltip();
        private final ParkingLot lot;

        private Pin(ParkingLot lot) {
            this.lot = lot;
            button.setId("pin-" + lot.id());
            button.getStyleClass().add("map-pin");
            button.setManaged(false);
            button.setMinSize(PIN_WIDTH, PIN_HEIGHT);
            button.setPrefSize(PIN_WIDTH, PIN_HEIGHT);
            button.setMaxSize(PIN_WIDTH, PIN_HEIGHT);
            button.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
            button.setAlignment(Pos.TOP_CENTER);
            SVGPath silhouette = new SVGPath();
            silhouette.setContent("M10 0 C4.5 0 0 4.5 0 10 C0 17 10 28 10 28 C10 28 20 17 20 10 C20 4.5 15.5 0 10 0 Z");
            silhouette.setFill(BLUE);
            statusHalf.setContent("M10 0 C15.5 0 20 4.5 20 10 C20 17 10 28 10 28 Z");
            statusHalf.setFill(RED);
            Circle opening = new Circle(10, 9.5, 4.5, Color.WHITE);
            Pane artwork = new Pane(silhouette, statusHalf, opening);
            artwork.setMinSize(20, 28);
            artwork.setPrefSize(20, 28);
            artwork.setMaxSize(20, 28);
            StackPane centeredPin = new StackPane(artwork);
            centeredPin.setMinHeight(28);
            centeredPin.setPrefHeight(28);
            centeredPin.setMaxHeight(28);
            badge.setAlignment(Pos.CENTER);
            badge.setMouseTransparent(true);
            VBox graphic = new VBox(1, centeredPin, badge);
            graphic.setMinWidth(38);
            graphic.setPrefWidth(38);
            graphic.setMaxWidth(38);
            graphic.setMaxHeight(VBox.USE_PREF_SIZE);
            graphic.setAlignment(Pos.TOP_CENTER);
            graphic.setMouseTransparent(true);
            button.setGraphic(graphic);
            button.setTooltip(tooltip);
            update(null, false, true);
        }

        private void update(LotAvailability availability, boolean eligible, boolean selectable) {
            String status = availability == null ? "No data"
                    : availability.isFull() ? "Full" : availability.available() + " free";
            Color color = !eligible ? RED : availability == null ? Color.web("#999999")
                    : availability.isFull() ? RED : GREEN;
            statusHalf.setFill(color);
            badge.setText(lot.id());
            badge.setVisible(eligible);
            badge.setManaged(eligible);
            badge.setStyle("-fx-background-color: "
                    + (availability == null ? "#c9c9c9" : availability.isFull() ? "#ff3448" : "#7be12b")
                    + "; -fx-text-fill: #2e352c; -fx-background-radius: 6; -fx-padding: 0 6;"
                    + " -fx-font-family: 'Arial'; -fx-font-size: 16px; -fx-font-weight: bold;");
            button.setDisable(!selectable);
            button.setFocusTraversable(selectable);
            String description = lot.name() + ". " + status
                    + (availability == null ? "" : " of " + availability.capacity() + " spaces")
                    + ". " + lot.permit().displayName()
                    + (selectable ? ". Select to view details." : ". Not eligible for the selected permit.");
            button.setAccessibleText(description);
            tooltip.setText(lot.name() + "\n" + status + " · " + lot.permit().displayName());
        }
    }
}
