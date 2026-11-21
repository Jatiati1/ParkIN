package edu.ttu.parkin.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;

import java.util.Objects;
import java.util.function.Consumer;

/** The supplied Figma sign-in screen, represented as a local prototype only. */
final class SignInView extends StackPane {
    SignInView(Consumer<String> signIn) {
        setId("sign-in-view");
        getStyleClass().add("figma-sign-in");
        getStylesheets().add(Objects.requireNonNull(getClass().getResource(
                "/edu/ttu/parkin/styles/login.css")).toExternalForm());
        setPadding(new Insets(28));

        Region logo = Ui.parkinBadge(true);
        StackPane.setAlignment(logo, Pos.TOP_LEFT);

        Label title = Ui.label("Sign in", "login-title");
        TextField email = new TextField();
        email.setId("email-field");
        email.setPromptText("some.user@ttu.edu");
        email.setAccessibleText("Texas Tech email address");
        email.getStyleClass().add("login-email");

        Label error = feedbackLabel("sign-in-error", "login-error");
        Label feedback = feedbackLabel("sign-in-feedback", "login-help");
        Runnable submit = () -> {
            feedback.setText("");
            error.setText("");
            try {
                signIn.accept(email.getText());
            } catch (IllegalArgumentException exception) {
                error.setText(exception.getMessage());
                email.requestFocus();
            }
        };
        email.textProperty().addListener((observable, oldValue, newValue) -> error.setText(""));
        email.setOnAction(event -> submit.run());

        Hyperlink create = new Hyperlink("Create one!");
        create.setId("account-create-link");
        create.getStyleClass().add("login-link");
        create.setOnAction(event -> {
            error.setText("");
            feedback.setText("Account creation is unavailable in this local prototype. Enter a TTU-style email to continue.");
        });
        HBox account = new HBox(4, Ui.label("No account?", "login-body"), create);
        account.setAlignment(Pos.CENTER_LEFT);

        Hyperlink recover = new Hyperlink("Can’t access your account?");
        recover.setId("account-recovery-link");
        recover.getStyleClass().add("login-link");
        recover.setOnAction(event -> {
            error.setText("");
            feedback.setText("This prototype uses no password. Enter a TTU-style email, such as some.user@ttu.edu, to continue.");
        });

        Button next = Ui.button("Next", "login-next", submit);
        next.setId("sign-in-button");
        next.setDefaultButton(true);
        next.setMinSize(126, 40);
        next.setPrefSize(126, 40);
        next.setMaxSize(126, 40);
        HBox actions = new HBox(next);
        actions.setAlignment(Pos.CENTER_RIGHT);

        VBox form = new VBox(microsoftWordmark(), title, email, error, account, recover, feedback, actions);
        form.setId("login-form");
        form.setAlignment(Pos.CENTER_LEFT);
        form.setMinWidth(280);
        form.setPrefWidth(420);
        form.setMaxWidth(420);
        form.setMaxHeight(Region.USE_PREF_SIZE);
        VBox.setMargin(title, new Insets(18, 0, 24, 0));
        VBox.setMargin(account, new Insets(20, 0, 18, 0));
        VBox.setMargin(actions, new Insets(30, 0, 0, 0));
        VBox.setMargin(error, new Insets(8, 0, 0, 0));
        VBox.setMargin(feedback, new Insets(14, 0, 0, 0));

        Label clarification = Ui.wrapped(
                "Local prototype · Enter a TTU-style email to explore. No Microsoft account is connected.",
                "login-clarification");
        clarification.setMaxWidth(650);
        clarification.setAlignment(Pos.CENTER);
        clarification.setMouseTransparent(true);
        StackPane.setAlignment(clarification, Pos.BOTTOM_CENTER);
        getChildren().addAll(form, logo, clarification);
    }

    private Label feedbackLabel(String id, String styleClass) {
        Label feedback = Ui.wrapped("", styleClass);
        feedback.setId(id);
        feedback.managedProperty().bind(feedback.textProperty().isNotEmpty());
        feedback.visibleProperty().bind(feedback.managedProperty());
        return feedback;
    }

    private HBox microsoftWordmark() {
        GridPane mark = new GridPane();
        mark.setHgap(2);
        mark.setVgap(2);
        mark.add(new Rectangle(13, 13, Color.web("#f25022")), 0, 0);
        mark.add(new Rectangle(13, 13, Color.web("#7fba00")), 1, 0);
        mark.add(new Rectangle(13, 13, Color.web("#00a4ef")), 0, 1);
        mark.add(new Rectangle(13, 13, Color.web("#ffb900")), 1, 1);
        mark.setAccessibleText("Microsoft logo, shown as part of the prototype design");
        HBox wordmark = new HBox(8, mark, Ui.label("Microsoft", "microsoft-wordmark"));
        wordmark.setAlignment(Pos.CENTER_LEFT);
        return wordmark;
    }
}
