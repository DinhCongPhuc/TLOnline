package main.java.client.view;

import javafx.animation.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.util.Duration;
import main.java.client.controller.AppController;

public class LoginView extends StackPane {

    private TextField usernameField;
    private PasswordField passwordField;
    private Button loginBtn;
    private Hyperlink registerLink;

    // Payload gửi qua mạng
    static class AuthPayload {
        String username;
        String password;
        AuthPayload(String u, String p) {
            this.username = u;
            this.password = p;
        }
    }

    public LoginView(AppController app) {
        buildUI(app);
        startAnimations();
    }

    private void buildUI(AppController app) {
        // ===== BACKGROUND GRADIENT =====
        Rectangle background = new Rectangle();
        LinearGradient gradient = new LinearGradient(
                0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#667eea")),
                new Stop(0.5, Color.web("#764ba2")),
                new Stop(1, Color.web("#f093fb"))
        );
        background.setFill(gradient);
        background.widthProperty().bind(widthProperty());
        background.heightProperty().bind(heightProperty());

        // ===== ANIMATED PARTICLES =====
        Pane particlesPane = createParticles();

        // ===== LOGIN CARD =====
        VBox loginCard = new VBox(25);
        loginCard.setAlignment(Pos.CENTER);
        loginCard.setPadding(new Insets(50, 60, 50, 60));
        loginCard.setMaxWidth(450);
        loginCard.setStyle("""
            -fx-background-color: rgba(255, 255, 255, 0.95);
            -fx-background-radius: 30;
            -fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.3), 40, 0.3, 0, 10);
        """);

        // ===== LOGO + TITLE =====
        VBox headerBox = new VBox(15);
        headerBox.setAlignment(Pos.CENTER);

        // ANIMATED LOGO
        Circle logoCircle = new Circle(50);
        logoCircle.setFill(new LinearGradient(
                0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#667eea")),
                new Stop(1, Color.web("#764ba2"))
        ));
        logoCircle.setEffect(new DropShadow(20, Color.web("#667eea", 0.6)));

        Label logoText = new Label("🎮");
        logoText.setFont(Font.font(50));
        logoText.setTextFill(Color.WHITE);

        StackPane logo = new StackPane(logoCircle, logoText);

        Label title = new Label("TIẾN LÊN ONLINE");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 32));
        title.setTextFill(Color.web("#667eea"));
        title.setEffect(new DropShadow(10, Color.web("#667eea", 0.3)));

        Label subtitle = new Label("Chào mừng bạn trở lại!");
        subtitle.setFont(Font.font("Arial", FontWeight.NORMAL, 16));
        subtitle.setTextFill(Color.web("#666666"));

        headerBox.getChildren().addAll(logo, title, subtitle);

        // ===== USERNAME INPUT =====
        VBox usernameBox = createInputField("👤", "Tên đăng nhập");
        usernameField = (TextField) ((HBox) usernameBox.getChildren().get(0)).getChildren().get(1);

        // ===== PASSWORD INPUT =====
        VBox passwordBox = createPasswordField("🔒", "Mật khẩu");
        passwordField = (PasswordField) ((HBox) passwordBox.getChildren().get(0)).getChildren().get(1);

        // ===== LOGIN BUTTON =====
        loginBtn = new Button("ĐĂNG NHẬP");
        loginBtn.setFont(Font.font("Arial", FontWeight.BOLD, 18));
        loginBtn.setTextFill(Color.WHITE);
        loginBtn.setMaxWidth(Double.MAX_VALUE);
        loginBtn.setPrefHeight(50);
        loginBtn.setStyle("""
            -fx-background-color: linear-gradient(to right, #667eea, #764ba2);
            -fx-background-radius: 25;
            -fx-cursor: hand;
            -fx-effect: dropshadow(gaussian, rgba(102, 126, 234, 0.4), 15, 0.4, 0, 5);
        """);

        // HOVER EFFECT
        loginBtn.setOnMouseEntered(e -> {
            loginBtn.setScaleX(1.03);
            loginBtn.setScaleY(1.03);
            loginBtn.setStyle("""
                -fx-background-color: linear-gradient(to right, #764ba2, #667eea);
                -fx-background-radius: 25;
                -fx-cursor: hand;
                -fx-effect: dropshadow(gaussian, rgba(102, 126, 234, 0.6), 20, 0.5, 0, 5);
            """);
        });

        loginBtn.setOnMouseExited(e -> {
            loginBtn.setScaleX(1.0);
            loginBtn.setScaleY(1.0);
            loginBtn.setStyle("""
                -fx-background-color: linear-gradient(to right, #667eea, #764ba2);
                -fx-background-radius: 25;
                -fx-cursor: hand;
                -fx-effect: dropshadow(gaussian, rgba(102, 126, 234, 0.4), 15, 0.4, 0, 5);
            """);
        });

        // ===== REGISTER LINK =====
        HBox registerBox = new HBox(8);
        registerBox.setAlignment(Pos.CENTER);

        Label registerPrompt = new Label("Chưa có tài khoản?");
        registerPrompt.setFont(Font.font("Arial", 14));
        registerPrompt.setTextFill(Color.web("#666666"));

        registerLink = new Hyperlink("Đăng ký ngay");
        registerLink.setFont(Font.font("Arial", FontWeight.BOLD, 14));
        registerLink.setTextFill(Color.web("#667eea"));
        registerLink.setUnderline(true);
        registerLink.setBorder(null);
        registerLink.setStyle("-fx-cursor: hand;");

        registerBox.getChildren().addAll(registerPrompt, registerLink);

        // ===== DIVIDER =====
        Separator divider = new Separator();
        divider.setMaxWidth(300);

        // ===== SOCIAL LOGIN (Optional) =====
        Label orLabel = new Label("HOẶC");
        orLabel.setFont(Font.font("Arial", FontWeight.BOLD, 12));
        orLabel.setTextFill(Color.web("#999999"));

        HBox socialButtons = new HBox(15);
        socialButtons.setAlignment(Pos.CENTER);

        Button fbBtn = createSocialButton("📘", "#3b5998");
        Button ggBtn = createSocialButton("🔍", "#db4437");
        Button ghBtn = createSocialButton("🐙", "#333333");

        socialButtons.getChildren().addAll(fbBtn, ggBtn, ghBtn);

        // ===== ASSEMBLE CARD =====
        loginCard.getChildren().addAll(
                headerBox,
                usernameBox,
                passwordBox,
                loginBtn,
                divider,
                registerBox,
                orLabel,
                socialButtons
        );

        // ===== EVENT HANDLERS =====
        loginBtn.setOnAction(e -> handleLogin(app));
        registerLink.setOnAction(e -> app.showRegisterView());

        // ENTER KEY
        usernameField.setOnAction(e -> passwordField.requestFocus());
        passwordField.setOnAction(e -> handleLogin(app));

        // ===== COMPOSE =====
        getChildren().addAll(background, particlesPane, loginCard);
    }

    private VBox createInputField(String icon, String placeholder) {
        VBox container = new VBox(8);

        HBox inputBox = new HBox(12);
        inputBox.setAlignment(Pos.CENTER_LEFT);
        inputBox.setPadding(new Insets(12, 15, 12, 15));
        inputBox.setStyle("""
            -fx-background-color: #f5f5f5;
            -fx-background-radius: 15;
            -fx-border-color: #e0e0e0;
            -fx-border-width: 1;
            -fx-border-radius: 15;
        """);

        Label iconLabel = new Label(icon);
        iconLabel.setFont(Font.font(20));

        TextField field = new TextField();
        field.setPromptText(placeholder);
        field.setFont(Font.font("Arial", 15));
        field.setStyle("""
            -fx-background-color: transparent;
            -fx-text-fill: #333333;
            -fx-prompt-text-fill: #999999;
            -fx-border-width: 0;
        """);
        field.setPrefWidth(300);

        inputBox.getChildren().addAll(iconLabel, field);

        // FOCUS EFFECT
        field.focusedProperty().addListener((obs, old, focused) -> {
            if (focused) {
                inputBox.setStyle("""
                    -fx-background-color: white;
                    -fx-background-radius: 15;
                    -fx-border-color: #667eea;
                    -fx-border-width: 2;
                    -fx-border-radius: 15;
                    -fx-effect: dropshadow(gaussian, rgba(102, 126, 234, 0.3), 10, 0.3, 0, 0);
                """);
            } else {
                inputBox.setStyle("""
                    -fx-background-color: #f5f5f5;
                    -fx-background-radius: 15;
                    -fx-border-color: #e0e0e0;
                    -fx-border-width: 1;
                    -fx-border-radius: 15;
                """);
            }
        });

        container.getChildren().add(inputBox);
        return container;
    }

    private VBox createPasswordField(String icon, String placeholder) {
        VBox container = new VBox(8);

        HBox inputBox = new HBox(12);
        inputBox.setAlignment(Pos.CENTER_LEFT);
        inputBox.setPadding(new Insets(12, 15, 12, 15));
        inputBox.setStyle("""
            -fx-background-color: #f5f5f5;
            -fx-background-radius: 15;
            -fx-border-color: #e0e0e0;
            -fx-border-width: 1;
            -fx-border-radius: 15;
        """);

        Label iconLabel = new Label(icon);
        iconLabel.setFont(Font.font(20));

        PasswordField field = new PasswordField();
        field.setPromptText(placeholder);
        field.setFont(Font.font("Arial", 15));
        field.setStyle("""
            -fx-background-color: transparent;
            -fx-text-fill: #333333;
            -fx-prompt-text-fill: #999999;
            -fx-border-width: 0;
        """);
        field.setPrefWidth(300);

        inputBox.getChildren().addAll(iconLabel, field);

        // FOCUS EFFECT
        field.focusedProperty().addListener((obs, old, focused) -> {
            if (focused) {
                inputBox.setStyle("""
                    -fx-background-color: white;
                    -fx-background-radius: 15;
                    -fx-border-color: #667eea;
                    -fx-border-width: 2;
                    -fx-border-radius: 15;
                    -fx-effect: dropshadow(gaussian, rgba(102, 126, 234, 0.3), 10, 0.3, 0, 0);
                """);
            } else {
                inputBox.setStyle("""
                    -fx-background-color: #f5f5f5;
                    -fx-background-radius: 15;
                    -fx-border-color: #e0e0e0;
                    -fx-border-width: 1;
                    -fx-border-radius: 15;
                """);
            }
        });

        container.getChildren().add(inputBox);
        return container;
    }

    private Button createSocialButton(String icon, String color) {
        Button btn = new Button(icon);
        btn.setFont(Font.font(24));
        btn.setPrefSize(50, 50);
        btn.setStyle(String.format("""
            -fx-background-color: %s;
            -fx-background-radius: 25;
            -fx-cursor: hand;
            -fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.2), 8, 0.3, 0, 3);
        """, color));

        btn.setOnMouseEntered(e -> {
            btn.setScaleX(1.1);
            btn.setScaleY(1.1);
        });

        btn.setOnMouseExited(e -> {
            btn.setScaleX(1.0);
            btn.setScaleY(1.0);
        });

        return btn;
    }

    private Pane createParticles() {
        Pane pane = new Pane();
        pane.setMouseTransparent(true);

        for (int i = 0; i < 20; i++) {
            Circle particle = new Circle(Math.random() * 3 + 1, Color.WHITE);
            particle.setOpacity(0.3);
            particle.layoutXProperty().bind(widthProperty().multiply(Math.random()));
            particle.layoutYProperty().bind(heightProperty().multiply(Math.random()));

            TranslateTransition tt = new TranslateTransition(
                    Duration.seconds(10 + Math.random() * 10), particle
            );
            tt.setByY(-300 - Math.random() * 200);
            tt.setCycleCount(Timeline.INDEFINITE);
            tt.play();

            FadeTransition ft = new FadeTransition(Duration.seconds(3), particle);
            ft.setFromValue(0.1);
            ft.setToValue(0.5);
            ft.setCycleCount(Timeline.INDEFINITE);
            ft.setAutoReverse(true);
            ft.play();

            pane.getChildren().add(particle);
        }

        return pane;
    }

    private void startAnimations() {
        // PULSE ANIMATION cho logo
        Circle logoCircle = (Circle) ((StackPane) ((VBox) ((VBox) getChildren().get(2))
                .getChildren().get(0)).getChildren().get(0)).getChildren().get(0);

        ScaleTransition pulse = new ScaleTransition(Duration.seconds(1.5), logoCircle);
        pulse.setFromX(1.0);
        pulse.setFromY(1.0);
        pulse.setToX(1.1);
        pulse.setToY(1.1);
        pulse.setCycleCount(Timeline.INDEFINITE);
        pulse.setAutoReverse(true);
        pulse.play();
    }

    private void handleLogin(AppController app) {
        String user = usernameField.getText().trim();
        String pass = passwordField.getText().trim();

        if (user.isEmpty() || pass.isEmpty()) {
            showAlert("⚠️ Thông báo", "Vui lòng nhập đầy đủ tên đăng nhập và mật khẩu!", Alert.AlertType.WARNING);
            return;
        }

        // Hiệu ứng loading
        loginBtn.setText("⏳ Đang đăng nhập...");
        loginBtn.setDisable(true);

        app.getClient().send("LOGIN", new AuthPayload(user, pass));

        // Timeout 3 giây tự động enable lại
        PauseTransition timeout = new PauseTransition(Duration.seconds(3));
        timeout.setOnFinished(e -> {
            loginBtn.setText("ĐĂNG NHẬP");
            loginBtn.setDisable(false);
        });
        timeout.play();
    }

    private void showAlert(String title, String message, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public StackPane getRoot() {
        return this;
    }
}