package main.java.client.view;

import javafx.animation.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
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

public class RegisterView extends StackPane {

    private TextField usernameField;
    private PasswordField passwordField;
    private PasswordField confirmPasswordField;
    private Button registerBtn;
    private Hyperlink loginLink;

    static class AuthPayload {
        String username;
        String password;
        AuthPayload(String u, String p) {
            this.username = u;
            this.password = p;
        }
    }

    public RegisterView(AppController app) {
        buildUI(app);
    }

    private void buildUI(AppController app) {
        // ===== BACKGROUND =====
        Rectangle background = new Rectangle();
        LinearGradient gradient = new LinearGradient(
                0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#f093fb")),
                new Stop(0.5, Color.web("#f5576c")),
                new Stop(1, Color.web("#4facfe"))
        );
        background.setFill(gradient);
        background.widthProperty().bind(widthProperty());
        background.heightProperty().bind(heightProperty());

        // ===== CARD =====
        VBox registerCard = new VBox(20);
        registerCard.setAlignment(Pos.CENTER);
        registerCard.setPadding(new Insets(50, 60, 50, 60));
        registerCard.setMaxWidth(450);
        registerCard.setStyle("""
            -fx-background-color: rgba(255, 255, 255, 0.95);
            -fx-background-radius: 30;
            -fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.3), 40, 0.3, 0, 10);
        """);

        // ===== HEADER =====
        VBox headerBox = new VBox(15);
        headerBox.setAlignment(Pos.CENTER);

        Circle logoCircle = new Circle(50);
        logoCircle.setFill(new LinearGradient(
                0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#f093fb")),
                new Stop(1, Color.web("#f5576c"))
        ));
        logoCircle.setEffect(new DropShadow(20, Color.web("#f5576c", 0.6)));

        Label logoText = new Label("✨");
        logoText.setFont(Font.font(50));

        StackPane logo = new StackPane(logoCircle, logoText);

        Label title = new Label("ĐĂNG KÝ TÀI KHOẢN");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 28));
        title.setTextFill(Color.web("#f5576c"));

        Label subtitle = new Label("Tạo tài khoản mới để bắt đầu!");
        subtitle.setFont(Font.font("Arial", 14));
        subtitle.setTextFill(Color.web("#666666"));

        headerBox.getChildren().addAll(logo, title, subtitle);

        // ===== INPUTS =====
        VBox usernameBox = createInputField("👤", "Tên đăng nhập");
        usernameField = (TextField) ((HBox) usernameBox.getChildren().get(0)).getChildren().get(1);

        VBox passwordBox = createPasswordField("🔒", "Mật khẩu");
        passwordField = (PasswordField) ((HBox) passwordBox.getChildren().get(0)).getChildren().get(1);

        VBox confirmBox = createPasswordField("🔐", "Xác nhận mật khẩu");
        confirmPasswordField = (PasswordField) ((HBox) confirmBox.getChildren().get(0)).getChildren().get(1);

        // ===== REGISTER BUTTON =====
        registerBtn = new Button("ĐĂNG KÝ NGAY");
        registerBtn.setFont(Font.font("Arial", FontWeight.BOLD, 18));
        registerBtn.setTextFill(Color.WHITE);
        registerBtn.setMaxWidth(Double.MAX_VALUE);
        registerBtn.setPrefHeight(50);
        registerBtn.setStyle("""
            -fx-background-color: linear-gradient(to right, #f093fb, #f5576c);
            -fx-background-radius: 25;
            -fx-cursor: hand;
            -fx-effect: dropshadow(gaussian, rgba(245, 87, 108, 0.4), 15, 0.4, 0, 5);
        """);

        registerBtn.setOnMouseEntered(e -> {
            registerBtn.setScaleX(1.03);
            registerBtn.setScaleY(1.03);
        });

        registerBtn.setOnMouseExited(e -> {
            registerBtn.setScaleX(1.0);
            registerBtn.setScaleY(1.0);
        });

        // ===== LOGIN LINK =====
        HBox loginBox = new HBox(8);
        loginBox.setAlignment(Pos.CENTER);

        Label loginPrompt = new Label("Đã có tài khoản?");
        loginPrompt.setFont(Font.font("Arial", 14));
        loginPrompt.setTextFill(Color.web("#666666"));

        loginLink = new Hyperlink("Đăng nhập ngay");
        loginLink.setFont(Font.font("Arial", FontWeight.BOLD, 14));
        loginLink.setTextFill(Color.web("#f5576c"));
        loginLink.setUnderline(true);
        loginLink.setStyle("-fx-cursor: hand;");

        loginBox.getChildren().addAll(loginPrompt, loginLink);

        // ===== ASSEMBLE =====
        registerCard.getChildren().addAll(
                headerBox,
                usernameBox,
                passwordBox,
                confirmBox,
                registerBtn,
                new Separator(),
                loginBox
        );

        // ===== EVENTS =====
        registerBtn.setOnAction(e -> handleRegister(app));
        loginLink.setOnAction(e -> app.showLoginView());
        confirmPasswordField.setOnAction(e -> handleRegister(app));

        getChildren().addAll(background, registerCard);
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

        field.focusedProperty().addListener((obs, old, focused) -> {
            if (focused) {
                inputBox.setStyle("""
                    -fx-background-color: white;
                    -fx-background-radius: 15;
                    -fx-border-color: #f5576c;
                    -fx-border-width: 2;
                    -fx-border-radius: 15;
                    -fx-effect: dropshadow(gaussian, rgba(245, 87, 108, 0.3), 10, 0.3, 0, 0);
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

        field.focusedProperty().addListener((obs, old, focused) -> {
            if (focused) {
                inputBox.setStyle("""
                    -fx-background-color: white;
                    -fx-background-radius: 15;
                    -fx-border-color: #f5576c;
                    -fx-border-width: 2;
                    -fx-border-radius: 15;
                    -fx-effect: dropshadow(gaussian, rgba(245, 87, 108, 0.3), 10, 0.3, 0, 0);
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

    private void handleRegister(AppController app) {
        String user = usernameField.getText().trim();
        String pass = passwordField.getText().trim();
        String confirm = confirmPasswordField.getText().trim();

        if (user.isEmpty() || pass.isEmpty() || confirm.isEmpty()) {
            showAlert("⚠️ Thông báo", "Vui lòng nhập đầy đủ thông tin!", Alert.AlertType.WARNING);
            return;
        }

        if (user.length() < 3) {
            showAlert("⚠️ Thông báo", "Tên đăng nhập phải có ít nhất 3 ký tự!", Alert.AlertType.WARNING);
            return;
        }

        if (pass.length() < 6) {
            showAlert("⚠️ Thông báo", "Mật khẩu phải có ít nhất 6 ký tự!", Alert.AlertType.WARNING);
            return;
        }

        if (!pass.equals(confirm)) {
            showAlert("⚠️ Thông báo", "Mật khẩu xác nhận không khớp!", Alert.AlertType.WARNING);
            return;
        }

        registerBtn.setText("⏳ Đang đăng ký...");
        registerBtn.setDisable(true);

        app.getClient().send("REGISTER", new AuthPayload(user, pass));

        PauseTransition timeout = new PauseTransition(Duration.seconds(3));
        timeout.setOnFinished(e -> {
            registerBtn.setText("ĐĂNG KÝ NGAY");
            registerBtn.setDisable(false);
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