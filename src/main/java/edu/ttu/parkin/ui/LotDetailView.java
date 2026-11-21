package edu.ttu.parkin.ui;

import edu.ttu.parkin.model.LotAvailability;
import edu.ttu.parkin.model.ParkingLot;
import edu.ttu.parkin.model.PermitType;
import edu.ttu.parkin.model.TrendPoint;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.chart.AreaChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.util.StringConverter;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.Locale;
import java.util.Objects;

/** Compact Figma-style lot sheet. The dashboard owns its position above the dock. */
public final class LotDetailView extends VBox {
    private static final String RED = "#ef1b2d";
    private static final String GREEN = "#4ace59";
    private static final DateTimeFormatter UPDATE_TIME = DateTimeFormatter
            .ofPattern("MMM d, HH:mm:ss z").withZone(ZoneId.of("America/Chicago"));

    private final ParkingLot lot;
    private final VBox readings = new VBox(7);
    private final Label updated = label("", "sheet-updated");
    private final Button alternative;

    public LotDetailView(ParkingLot lot, LotAvailability availability, boolean saved,
                         Runnable onClose, Runnable onSave, Runnable onRefresh,
                         Runnable onAlternative) {
        this.lot = Objects.requireNonNull(lot, "lot");
        Objects.requireNonNull(availability, "availability");
        getStylesheets().add(Objects.requireNonNull(getClass().getResource(
                "/edu/ttu/parkin/styles/sheets.css")).toExternalForm());
        setId("lot-detail");
        getStyleClass().addAll("lot-detail", "figma-detail");
        setMinWidth(490);
        setPrefWidth(520);
        setMaxWidth(550);
        setMinHeight(Region.USE_PREF_SIZE);
        setMaxHeight(Region.USE_PREF_SIZE);
        Separator divider = new Separator();
        divider.getStyleClass().add("sheet-divider");
        getChildren().addAll(header(lot, onClose), divider);

        getChildren().add(readings);
        updated.setId("detail-updated-at");
        updated.setTooltip(new Tooltip("This timestamp belongs to the simulated availability above."));
        Button refresh = action("\u21bb  Refresh", "refresh-button", "sheet-refresh", onRefresh);
        refresh.setAccessibleText("Refresh simulated availability for " + lot.id());
        HBox footer = new HBox(10, updated, spacer(), refresh);
        footer.setAlignment(Pos.CENTER_LEFT);
        getChildren().add(footer);

        Button save = action(saved ? "\u2605 Saved lot" : "\u2606 Save lot", "save-lot-button", "sheet-small-action", onSave);
        save.setAccessibleText((saved ? "Remove " : "Save ") + lot.id()
                + (saved ? " from saved lots" : " to saved lots"));
        HBox smallActions = new HBox(14, save, label("Simulated data", "sheet-demo-note"), spacer());
        smallActions.setAlignment(Pos.CENTER_LEFT);
        alternative = action("Find another lot \u2192", "alternative-button", "sheet-small-action", onAlternative);
        smallActions.getChildren().add(alternative);
        getChildren().add(smallActions);
        updateAvailability(availability);
    }

    void updateAvailability(LotAvailability availability) {
        setAccessibleText(lot.name() + ", " + availability.available()
                + " available spaces out of " + availability.capacity());
        updated.setText("\u25f7  Last Updated: " + UPDATE_TIME.format(availability.updatedAt()));
        updated.setAccessibleText("Simulated data last updated " + UPDATE_TIME.format(availability.updatedAt()));
        alternative.setVisible(availability.isFull());
        alternative.setManaged(availability.isFull());
        HBox available = metric(availability.available(), availability.capacity(),
                availability.availabilityPercent(), "Available Spaces", "available",
                availability.isFull() ? RED : GREEN, "available-count");
        HBox occupied = metric(availability.occupied(), availability.capacity(),
                availability.occupancyPercent(), "Occupied", "in use",
                availability.isFull() ? RED : "#9b9b9b", "occupied-count");
        Separator middle = new Separator(Orientation.VERTICAL);
        middle.getStyleClass().add("sheet-divider");
        middle.setPrefHeight(68);
        middle.setMaxHeight(68);
        HBox metrics = new HBox(12, available, middle, occupied);
        metrics.setAlignment(Pos.CENTER);
        HBox.setHgrow(available, Priority.ALWAYS);
        HBox.setHgrow(occupied, Priority.ALWAYS);

        Label chartTitle = label("\u2197   Parking Trends (Last 30 Days)", "sheet-chart-title");
        Label chartNote = label("Daily occupied % \u00b7 demo", "sheet-chart-note");
        HBox chartHeading = new HBox(10, chartTitle, spacer(), chartNote);
        chartHeading.setAlignment(Pos.CENTER_LEFT);
        VBox chartPanel = new VBox(2, chartHeading, trendChart(lot, availability));
        chartPanel.getStyleClass().add("sheet-chart-panel");
        readings.getChildren().setAll(metrics, chartPanel);
    }

    private HBox header(ParkingLot lot, Runnable onClose) {
        Label code = label(lot.id(), "sheet-lot-code");
        code.getStyleClass().add(lot.id().equals("C4") ? "sheet-code-red" : "sheet-code-gold");
        code.setAlignment(Pos.CENTER);
        code.setMinSize(49, 49);
        code.setPrefSize(49, 49);
        code.setMaxSize(49, 49);
        Label title = label(lot.name(), "sheet-lot-title");
        title.setId("detail-title");
        Label subtitle = label(lot.permit() == PermitType.COMMUTER_NORTH
                ? "Commuter Parking" : lot.permit().displayName(), "sheet-lot-subtitle");
        VBox heading = new VBox(4, title, subtitle);
        heading.setAlignment(Pos.CENTER_LEFT);
        heading.setMinWidth(0);
        HBox.setHgrow(heading, Priority.ALWAYS);
        Tooltip.install(heading, new Tooltip(lot.permit().displayName() + "\nAbout "
                + lot.walkMinutes() + " min walk to " + lot.landmark() + " (illustrative)"));
        Button close = action("\u00d7", "close-detail-button", "sheet-close", onClose);
        close.setAccessibleText("Close lot details");
        close.setTooltip(new Tooltip("Close lot details"));
        HBox header = new HBox(14, code, heading, close);
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    private HBox metric(int count, int capacity, double percentage, String caption,
                        String percentageCaption, String color, String id) {
        Circle track = new Circle(38, 38, 33, Color.TRANSPARENT);
        track.setStroke(Color.web("#555555"));
        track.setStrokeWidth(6);
        Arc progress = new Arc(38, 38, 33, 33, 90, -Math.max(0, Math.min(100, percentage)) * 3.6);
        progress.setType(ArcType.OPEN);
        progress.setFill(Color.TRANSPARENT);
        progress.setStroke(Color.web(color));
        progress.setStrokeWidth(6);
        Pane ring = new Pane(track, progress);
        if (count == 0) ring.getChildren().add(new Circle(38, 5, 3, Color.web(color)));
        ring.setMinSize(76, 76);
        ring.setMaxSize(76, 76);
        Label amount = label(Integer.toString(count), "sheet-metric-number");
        amount.setId(id);
        VBox numbers = new VBox(-2, amount, label("/ " + capacity, "sheet-metric-total"));
        numbers.setAlignment(Pos.CENTER);
        numbers.setMouseTransparent(true);
        StackPane visual = new StackPane(ring, numbers);
        visual.setMinSize(76, 76);
        visual.setMaxSize(76, 76);
        visual.setAccessibleText(count + " " + caption.toLowerCase(Locale.ROOT) + " out of " + capacity);
        Label percent = label(String.format(Locale.US, "%.0f%% %s", percentage, percentageCaption), "sheet-metric-percent");
        percent.setStyle("-fx-text-fill: " + (percentageCaption.equals("available") ? color : "#bcbcbc") + ";");
        VBox captions = new VBox(3, label(caption, "sheet-metric-caption"), percent);
        captions.setAlignment(Pos.CENTER_LEFT);
        HBox metric = new HBox(10, visual, captions);
        metric.setAlignment(Pos.CENTER_LEFT);
        metric.setMinWidth(0);
        return metric;
    }

    private AreaChart<Number, Number> trendChart(ParkingLot lot, LotAvailability availability) {
        LocalDate end = availability.trend().stream().map(TrendPoint::date)
                .max(Comparator.naturalOrder()).orElse(LocalDate.now());
        LocalDate start = end.minusDays(29);
        DateTimeFormatter dates = DateTimeFormatter.ofPattern("MM/dd");
        NumberAxis days = new NumberAxis(0, 29, 7);
        days.setTickLabelFormatter(new StringConverter<>() {
            @Override public String toString(Number value) { return start.plusDays(value.longValue()).format(dates); }
            @Override public Number fromString(String value) { throw new UnsupportedOperationException("Read-only chart axis"); }
        });
        days.setMinorTickVisible(false);
        days.setTickLabelGap(3);
        days.setTickLength(0);
        NumberAxis occupancy = new NumberAxis(0, 125, 25);
        occupancy.setTickLabelFormatter(new StringConverter<>() {
            @Override public String toString(Number value) { return value.doubleValue() <= 100 ? value.intValue() + "%" : ""; }
            @Override public Number fromString(String value) { return Double.parseDouble(value.replace("%", "")); }
        });
        occupancy.setMinorTickVisible(false);
        occupancy.setTickLength(0);
        occupancy.setTickLabelGap(5);
        AreaChart<Number, Number> chart = new AreaChart<>(days, occupancy);
        chart.setId("occupancy-chart");
        chart.getStyleClass().addAll("figma-trend", lot.id().equals("C3") ? "trend-green" : "trend-red");
        chart.setAnimated(false);
        chart.setCreateSymbols(true);
        chart.setLegendVisible(false);
        chart.setAlternativeColumnFillVisible(false);
        chart.setAlternativeRowFillVisible(false);
        chart.setVerticalGridLinesVisible(false);
        chart.setPrefHeight(142);
        chart.setMinHeight(142);
        chart.setMaxHeight(142);
        chart.setMinWidth(0);
        chart.setAccessibleText("Simulated daily occupied percentage from " + start + " through " + end);
        XYChart.Series<Number, Number> series = new XYChart.Series<>();
        series.setName("Occupied spaces (%)");
        var points = availability.trend().stream().sorted(Comparator.comparing(TrendPoint::date))
                .filter(point -> !point.date().isBefore(start) && !point.date().isAfter(end))
                .toList();
        for (int index = 0; index < points.size(); index++) {
            TrendPoint point = points.get(index);
            XYChart.Data<Number, Number> data = new XYChart.Data<>(
                    ChronoUnit.DAYS.between(start, point.date()), point.occupancyPercent());
            StackPane symbol = new StackPane();
            symbol.setVisible(index % 4 == 0 || index == points.size() - 1);
            data.setNode(symbol);
            series.getData().add(data);
        }
        chart.getData().add(series);
        return chart;
    }

    private static Button action(String title, String id, String styleClass, Runnable handler) {
        Button button = new Button(title);
        button.setId(id);
        button.getStyleClass().add(styleClass);
        button.setOnAction(event -> handler.run());
        return button;
    }

    private static Label label(String text, String styleClass) {
        Label label = new Label(text);
        label.getStyleClass().add(styleClass);
        return label;
    }

    private static Region spacer() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return spacer;
    }
}
