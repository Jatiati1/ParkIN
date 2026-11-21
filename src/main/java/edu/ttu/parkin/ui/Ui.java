package edu.ttu.parkin.ui;

import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.FillRule;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeType;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;

/** Small shared view helpers; all artwork is code-native and works offline. */
final class Ui {
    private Ui() { }

    static Label label(String text, String style) {
        Label label = new Label(text);
        label.getStyleClass().add(style);
        return label;
    }

    static Label wrapped(String text, String style) {
        Label label = label(text, style);
        label.setWrapText(true);
        label.setMaxWidth(Double.MAX_VALUE);
        return label;
    }

    static Button button(String text, String style, Runnable action) {
        Button button = new Button(text);
        button.getStyleClass().add(style);
        button.setOnAction(event -> action.run());
        return button;
    }

    static Region spacer() {
        Region region = new Region();
        HBox.setHgrow(region, Priority.ALWAYS);
        return region;
    }

    static HBox brand() {
        Label p = label("P", "brand-p");
        StackPane tile = new StackPane(p);
        tile.getStyleClass().add("brand-tile");
        HBox word = new HBox(label("park", "brand-word"), label("IN", "brand-accent"));
        word.setAlignment(Pos.CENTER_LEFT);
        HBox brand = new HBox(10, tile, word);
        brand.setAlignment(Pos.CENTER_LEFT);
        return brand;
    }

    /** Full wordmark for sign-in, or compact P/wireless tile for the map. */
    static Region parkinBadge(boolean full) {
        double width = full ? 190 : 112;
        double height = full ? 100 : 88;
        Pane artwork = new Pane();
        artwork.setMinSize(width, height);
        artwork.setPrefSize(width, height);
        artwork.setMaxSize(width, height);
        artwork.setAccessibleText("ParkIN");
        artwork.getStyleClass().add("parkin-badge");
        artwork.setStyle("-fx-background-color: #e80c11; -fx-background-radius: 26;"
                + " -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.28), 5, 0.2, 0, 4);");
        if (full) {
            Group wordmark = geometricWordmark();
            wordmark.setLayoutX(13);
            wordmark.setLayoutY(31);
            Text smallP = logoText("P", 150, 30, 17, Color.WHITE);
            Group waves = wireless();
            waves.setScaleX(.37);
            waves.setScaleY(.37);
            waves.setLayoutX(150);
            waves.setLayoutY(1);
            artwork.getChildren().addAll(wordmark, smallP, waves);
        } else {
            SVGPath p = logoPath("M0 0 L15 0 Q25 0 25 11 Q25 22 15 22 L9 22 L9 35 L0 35 Z "
                    + "M9 8 L9 14 L14 14 Q17 14 17 11 Q17 8 14 8 Z", Color.WHITE);
            p.setStrokeWidth(2);
            p.setLayoutX(23);
            p.setLayoutY(27);
            Group waves = wireless();
            waves.setLayoutX(53);
            waves.setLayoutY(20);
            artwork.getChildren().addAll(p, waves);
        }
        artwork.setMouseTransparent(true);
        return artwork;
    }

    /** Angular, outlined letterforms echo the supplied logo without relying on a font installation. */
    private static Group geometricWordmark() {
        SVGPath p = logoPath("M0 11 L22 11 L27 16 L27 33 L22 38 L7 38 L7 46 L0 46 Z "
                + "M7 18 L7 30 L20 30 L20 18 Z", Color.WHITE);
        SVGPath a = logoPath("M32 11 L55 11 L59 15 L59 38 L36 38 L32 34 L32 25 L36 21 "
                + "L52 21 L52 18 L32 18 Z M39 28 L39 31 L52 31 L52 28 Z", Color.WHITE);
        SVGPath r = logoPath("M64 11 L85 11 L85 18 L72 18 L72 38 L64 38 Z", Color.WHITE);
        SVGPath k = logoPath("M90 0 L98 0 L98 22 L108 11 L119 11 L107 24 L120 38 "
                + "L109 38 L98 27 L98 38 L90 38 Z", Color.WHITE);
        SVGPath i = logoPath("M124 0 L132 0 L132 38 L124 38 Z", Color.web("#f01626"));
        SVGPath n = logoPath("M138 0 L146 0 L157 23 L157 0 L165 0 L165 38 L157 38 "
                + "L146 15 L146 38 L138 38 Z", Color.web("#f01626"));
        return new Group(p, a, r, k, i, n);
    }

    private static SVGPath logoPath(String data, Color fill) {
        SVGPath path = new SVGPath();
        path.setContent(data);
        path.setFillRule(FillRule.EVEN_ODD);
        path.setFill(fill);
        path.setStroke(Color.web("#111111"));
        path.setStrokeWidth(1.35);
        path.setStrokeType(StrokeType.OUTSIDE);
        return path;
    }

    private static Text logoText(String text, double x, double y, double size, Color fill) {
        Text word = new Text(x, y, text);
        word.setFont(Font.font("Arial", FontWeight.BOLD, size));
        word.setFill(fill);
        word.setStroke(Color.web("#181818"));
        word.setStrokeWidth(size < 20 ? .7 : 1.25);
        word.setStrokeType(StrokeType.OUTSIDE);
        return word;
    }

    private static Group wireless() {
        String shape = "M0 0 C26 0 47 21 47 47 M0 13 C19 13 34 28 34 47 M0 26 C12 26 21 35 21 47";
        SVGPath outline = new SVGPath();
        outline.setContent(shape);
        outline.setFill(Color.TRANSPARENT);
        outline.setStroke(Color.web("#151515"));
        outline.setStrokeWidth(5.5);
        outline.setStrokeLineCap(StrokeLineCap.ROUND);
        SVGPath highlight = new SVGPath();
        highlight.setContent(shape);
        highlight.setFill(Color.TRANSPARENT);
        highlight.setStroke(Color.web("#ff2437"));
        highlight.setStrokeWidth(3);
        highlight.setStrokeLineCap(StrokeLineCap.ROUND);
        return new Group(outline, highlight);
    }

    static Node icon(String name) {
        SVGPath path = new SVGPath();
        path.setContent(switch (name) {
            case "home" -> "M2 10 L10 3 L18 10 L16 10 L16 18 L12 18 L12 12 L8 12 L8 18 L4 18 L4 10 Z";
            case "bookmark" -> "M5 2 L15 2 L15 19 L10 15 L5 19 Z";
            case "search" -> "M8 2 A6 6 0 1 0 8 14 A6 6 0 1 0 8 2 M12.5 12.5 L19 19";
            case "info" -> "M10 1 A9 9 0 1 0 10 19 A9 9 0 1 0 10 1 M10 8 L10 15 M10 4.5 L10 5.5";
            default -> "M10 2 A4 4 0 1 0 10 10 A4 4 0 1 0 10 2 M3 19 L3 17 A7 7 0 0 1 17 17 L17 19 Z";
        });
        path.getStyleClass().add("icon");
        if (name.equals("search") || name.equals("info")) path.getStyleClass().add("line-icon");
        StackPane container = new StackPane(path);
        container.setMinSize(22, 22);
        container.setPrefSize(22, 22);
        container.setMaxSize(22, 22);
        container.setMouseTransparent(true);
        return container;
    }
}
