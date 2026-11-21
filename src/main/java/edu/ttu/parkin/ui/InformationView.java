package edu.ttu.parkin.ui;

import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.shape.SVGPath;

import java.util.Objects;

/** Parking guide with the Figma quick-link tiles and the shared bottom dock. */
public final class InformationView extends BorderPane {
    private final ScrollPane scroll = new ScrollPane();

    public InformationView(Node profile, Runnable choosePermit, Runnable openParkingSite) {
        getStylesheets().add(Objects.requireNonNull(getClass().getResource(
                "/edu/ttu/parkin/styles/sheets.css")).toExternalForm());
        setId("information-view");
        getStyleClass().add("information-screen");
        HBox brand = new HBox(Ui.label("park", "info-brand-white"), Ui.label("IN", "info-brand-red"));
        HBox masthead = new HBox(brand, Ui.spacer(), profile);
        masthead.setAlignment(Pos.CENTER_LEFT);
        VBox head = new VBox(4, masthead, Ui.label("Information", "information-title"),
                Ui.wrapped("Everything you need to know about parking at Texas Tech.", "information-intro"));
        head.setMaxWidth(700);
        StackPane banner = new StackPane(head);
        banner.getStyleClass().add("information-header");

        HBox ruleHeader = heading(icon("tech"), "Parking Rules",
                "Help keep campus safe and accessible. Follow posted signs and parking regulations.");
        VBox rules = new VBox(7, ruleHeader, new Separator(),
                rule("◉", "Observe posted speed limits."),
                rule("⊘", "Keep fire lanes clear."),
                rule("♿", "Use accessible spaces with the required authorization."));
        rules.setId("information-rules");
        rules.getStyleClass().addAll("information-card", "rules-card");

        HBox chips = new HBox(6);
        for (String name : new String[]{"Commuter", "Residence Hall", "Faculty/Staff", "Park & Pay"}) {
            Button chip = Ui.button(name, "permit-chip", name.equals("Faculty/Staff") ? openParkingSite : choosePermit);
            chips.getChildren().add(chip);
        }
        VBox permits = new VBox(10, heading(icon("car"), "Permit Information",
                "Learn about the different parking permits and find the one that fits your needs."), chips);
        permits.setId("information-permits");
        permits.getStyleClass().add("information-card");

        VBox events = new VBox(8, Ui.label("Events & Closures", "information-section-title"),
                Ui.wrapped("Check Texas Tech Transportation & Parking Services for current event parking and lot closures.", "information-body"),
                Ui.button("Open TTU Parking ↗", "info-resource", openParkingSite));
        events.getStyleClass().add("information-card");
        VBox faqs = new VBox(7, Ui.label("FAQs", "information-section-title"),
                Ui.label("What do the map colors mean?", "information-row-title"),
                Ui.wrapped("Yellow areas match your permit. Green badges mark lots with available spaces, and red badges mark full lots.", "information-body"),
                Ui.label("Where do my saved lots go?", "information-row-title"),
                Ui.wrapped("The bookmark button opens the lots you saved on this device for your demo email.", "information-body"));
        faqs.getStyleClass().add("information-card");
        HBox tiles = new HBox(8,
                tile("Parking\nPermits", "permit", "info-choose-permit", choosePermit),
                tile("Parking\nRules", "car", "info-parking-rules", () -> scrollTo(rules)),
                tile("Events &\nClosures", "calendar", "info-events", () -> scrollTo(events)),
                tile("FAQs", "faq", "info-faqs", () -> scrollTo(faqs)));
        HBox quickHeading = new HBox(Ui.label("Quick Links", "information-section-title"), Ui.spacer(),
                Ui.button("See all  →", "info-resource", openParkingSite));
        quickHeading.setAlignment(Pos.CENTER_LEFT);
        VBox quick = new VBox(10, quickHeading, tiles);
        quick.setId("quick-links");
        quick.getStyleClass().add("information-card");

        VBox cards = new VBox(12, quick, rules, permits, events, faqs);
        cards.setMaxWidth(700);
        cards.setPadding(new Insets(14, 0, 180, 0));
        StackPane cardsArea = new StackPane(cards);
        cardsArea.setPadding(new Insets(0, 20, 0, 20));
        scroll.setContent(new VBox(banner, cardsArea));
        scroll.setFitToWidth(true);
        scroll.setId("information-scroll");
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("information-scroll");
        setCenter(scroll);
    }

    private HBox heading(Node icon, String title, String description) {
        VBox copy = new VBox(2, Ui.label(title, "information-section-title"), Ui.wrapped(description, "information-body"));
        copy.setMinWidth(0);
        HBox header = new HBox(14, icon, copy);
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    private HBox rule(String symbol, String text) {
        Label mark = Ui.label(symbol, "rule-symbol");
        if (symbol.equals("♿")) mark.getStyleClass().add("accessible-symbol");
        HBox line = new HBox(12, mark, Ui.label(text, "information-body"));
        line.setAlignment(Pos.CENTER_LEFT);
        return line;
    }

    private Button tile(String title, String glyph, String id, Runnable action) {
        Button tile = Ui.button(title, "quick-tile", action);
        tile.setId(id);
        tile.setContentDisplay(ContentDisplay.TOP);
        tile.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        tile.setGraphic(icon(glyph));
        tile.setPrefWidth(1);
        tile.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(tile, Priority.ALWAYS);
        return tile;
    }

    private Node icon(String name) {
        SVGPath shape = new SVGPath();
        shape.setContent(switch (name) {
            case "permit" -> "M5 2 H21 V24 H5 Z M9 8 H17 M9 13 H17 M9 18 H15";
            case "calendar" -> "M3 5 H23 V24 H3 Z M3 10 H23 M8 2 V7 M18 2 V7 M8 14 H10 M15 14 H17 M8 18 H10";
            case "car" -> "M3 13 L6 6 H20 L23 13 V21 H20 V18 H6 V21 H3 Z M4 12 H22 M7 15 H9 M17 15 H19";
            case "tech" -> "M2 3 H25 V10 H21 V7 H17 V21 H20 V24 H8 V21 H11 V7 H6 V10 H2 Z";
            default -> "M13 2 A11 11 0 1 0 13 24 A11 11 0 1 0 13 2 M9 10 C9 5 18 5 17 10 C17 13 13 13 13 16 M13 18 V20";
        });
        shape.getStyleClass().add("guide-glyph");
        if (name.equals("tech")) shape.getStyleClass().add("tech-glyph");
        StackPane box = new StackPane(shape);
        box.setMinSize(30, 30);
        box.setPrefSize(30, 30);
        box.setMaxSize(30, 30);
        return box;
    }

    private void scrollTo(Node section) {
        scroll.applyCss();
        scroll.layout();
        Node content = scroll.getContent();
        Bounds bounds = content.sceneToLocal(section.localToScene(section.getLayoutBounds()));
        double distance = content.getLayoutBounds().getHeight() - scroll.getViewportBounds().getHeight();
        if (distance > 0) scroll.setVvalue(Math.clamp((bounds.getMinY() - 12) / distance, 0, 1));
    }
}
