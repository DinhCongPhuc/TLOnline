package main.java.client.view;

import com.google.gson.JsonObject;
import javafx.animation.*;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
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

public class DashboardView extends StackPane {

    private AppController app;
    private String username;
    private VBox statsCard;
    private Label pointsLabel;
    private Label tierLabel;
    private Label winRateLabel;

    public DashboardView(AppController app, String username) {
        this.app = app;
        this.username = username;

        buildUI();
        loadUserStats();
        startAnimations();
    }

    private void buildUI() {
        // ===== BACKGROUND GRADIENT ĐỘNG =====
        Rectangle background = new Rectangle();
        LinearGradient gradient = new LinearGradient(
                0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#0f2027")),
                new Stop(0.5, Color.web("#203a43")),
                new Stop(1, Color.web("#2c5364"))
        );
        background.setFill(gradient);
        background.widthProperty().bind(widthProperty());
        background.heightProperty().bind(heightProperty());

        // ===== PARTICLES EFFECT =====
        Pane particlesPane = createParticlesEffect();

        // ===== MAIN CONTENT với ScrollPane =====
        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background: transparent; -fx-background-color: transparent;");
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);

        VBox mainContent = new VBox(30);
        mainContent.setAlignment(Pos.TOP_CENTER);
        mainContent.setPadding(new Insets(30, 50, 30, 50));
        mainContent.setMaxWidth(1200);

        // HEADER + USER INFO
        HBox header = createHeader();

        // STATS CARD
        statsCard = createStatsCard();

        // ACTION BUTTONS
        HBox actionButtons = createActionButtons();

        // QUICK STATS GRID
        GridPane quickStats = createQuickStatsGrid();

        mainContent.getChildren().addAll(header, statsCard, actionButtons, quickStats);

        // CENTER CONTENT
        HBox centerWrapper = new HBox(mainContent);
        centerWrapper.setAlignment(Pos.TOP_CENTER);

        scrollPane.setContent(centerWrapper);

        // COMPOSE LAYERS
        getChildren().addAll(background, particlesPane, scrollPane);
    }

    private HBox createHeader() {
        // AVATAR
        Circle avatarClip = new Circle(40);
        ImageView avatar = new ImageView(new Image(getClass().getResource("/assets/avatar.jpg").toString()));
        avatar.setFitWidth(80);
        avatar.setFitHeight(80);
        avatar.setClip(avatarClip);

        DropShadow avatarGlow = new DropShadow(20, Color.web("#00d2ff"));
        avatarGlow.setSpread(0.4);
        avatar.setEffect(avatarGlow);

        // USER INFO
        VBox userInfo = new VBox(5);
        userInfo.setAlignment(Pos.CENTER_LEFT);

        Label welcomeLabel = new Label("Chào mừng trở lại,");
        welcomeLabel.setFont(Font.font("Arial", FontWeight.NORMAL, 14));
        welcomeLabel.setTextFill(Color.web("#B0BEC5"));

        Label usernameLabel = new Label(username);
        usernameLabel.setFont(Font.font("Arial", FontWeight.BOLD, 26));
        usernameLabel.setTextFill(Color.WHITE);

        DropShadow textGlow = new DropShadow(15, Color.web("#00d2ff"));
        usernameLabel.setEffect(textGlow);

        userInfo.getChildren().addAll(welcomeLabel, usernameLabel);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // LOGOUT BUTTON
        Button btnLogout = createGlassButton("🚪 Đăng xuất", "#f44336");
        btnLogout.setOnAction(e -> {
            app.showLoginView();
        });

        HBox header = new HBox(20, avatar, userInfo, spacer, btnLogout);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(10));

        return header;
    }

    private VBox createStatsCard() {
        VBox card = new VBox(15);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(30));
        card.setMaxWidth(700);
        card.setStyle("""
            -fx-background-color: rgba(255, 255, 255, 0.05);
            -fx-background-radius: 25;
            -fx-border-color: rgba(0, 210, 255, 0.3);
            -fx-border-width: 2;
            -fx-border-radius: 25;
            -fx-effect: dropshadow(gaussian, rgba(0, 210, 255, 0.4), 25, 0.4, 0, 0);
        """);

        // TIER ICON + NAME
        tierLabel = new Label("🥈 Loading...");
        tierLabel.setFont(Font.font("Arial", FontWeight.BOLD, 32));
        tierLabel.setTextFill(Color.web("#FFD700"));

        // POINTS
        pointsLabel = new Label("0 Điểm");
        pointsLabel.setFont(Font.font("Arial", FontWeight.BOLD, 42));
        pointsLabel.setTextFill(Color.WHITE);

        DropShadow pointsGlow = new DropShadow(20, Color.web("#FFD700"));
        pointsGlow.setSpread(0.6);
        pointsLabel.setEffect(pointsGlow);

        // WIN RATE
        winRateLabel = new Label("Tỷ lệ thắng: 0%");
        winRateLabel.setFont(Font.font("Arial", FontWeight.NORMAL, 16));
        winRateLabel.setTextFill(Color.web("#B0BEC5"));

        // PROGRESS BAR (NEXT RANK)
        ProgressBar rankProgress = new ProgressBar(0.65);
        rankProgress.setPrefWidth(500);
        rankProgress.setPrefHeight(12);
        // ⭐ SỬA: Dùng -fx-accent thay vì gradient trực tiếp
        rankProgress.setStyle("""
            -fx-accent: #00d2ff;
            -fx-background-radius: 8;
            -fx-border-radius: 8;
        """);

        Label progressLabel = new Label("350 điểm nữa để lên hạng Vàng");
        progressLabel.setFont(Font.font("Arial", 14));
        progressLabel.setTextFill(Color.web("#B0BEC5"));

        card.getChildren().addAll(tierLabel, pointsLabel, winRateLabel, rankProgress, progressLabel);
        return card;
    }

    private HBox createActionButtons() {
        HBox buttons = new HBox(20);
        buttons.setAlignment(Pos.CENTER);
        buttons.setPadding(new Insets(15));

        // QUICK PLAY BUTTON (GIANT)
        VBox quickPlayBox = createGameModeButton(
                "⚡ CHƠI NGAY",
                "Tìm trận nhanh",
                "#4CAF50",
                () -> {
                    app.requestQuickPlay();
                    showLoadingOverlay("Đang tìm đối thủ...");
                }
        );
        quickPlayBox.lookup(".label").setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: white;");


        // CREATE ROOM BUTTON
        VBox createRoomBox = createGameModeButton(
                "🎮 TẠO PHÒNG",
                "Chơi với bạn bè",
                "#2196F3",
                () -> app.showRoom()
        );
        createRoomBox.lookup(".label").setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: white;");

        // RANKING BUTTON
        VBox rankingBox = createGameModeButton(
                "🏆 XẾP HẠNG",
                "Top cao thủ",
                "#FF9800",
                () -> app.showLeaderboard()
        );
        rankingBox.lookup(".label").setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: white;");


        buttons.getChildren().addAll(quickPlayBox, createRoomBox, rankingBox);
        return buttons;
    }

    private VBox createGameModeButton(String title, String subtitle, String color, Runnable action) {
        VBox box = new VBox(8);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(25, 40, 25, 40));
        box.setPrefWidth(220);
        box.setPrefHeight(140);
        box.setStyle(String.format("""
            -fx-background-color: %s;
            -fx-background-radius: 20;
            -fx-cursor: hand;
            -fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.5), 15, 0.3, 0, 4);
        """, color));

        Label titleLabel = new Label(title);
        titleLabel.setFont(Font.font("Arial", FontWeight.BOLD, 22));
        titleLabel.setTextFill(Color.WHITE);

        Label subtitleLabel = new Label(subtitle);
        subtitleLabel.setFont(Font.font("Arial", FontWeight.NORMAL, 14));
        subtitleLabel.setTextFill(Color.web("#E0E0E0"));

        box.getChildren().addAll(titleLabel, subtitleLabel);

        // HOVER ANIMATION
        ScaleTransition scaleUp = new ScaleTransition(Duration.millis(200), box);
        scaleUp.setToX(1.05);
        scaleUp.setToY(1.05);

        ScaleTransition scaleDown = new ScaleTransition(Duration.millis(200), box);
        scaleDown.setToX(1.0);
        scaleDown.setToY(1.0);

        box.setOnMouseEntered(e -> {
            scaleUp.play();
            box.setStyle(box.getStyle() + "-fx-effect: dropshadow(gaussian, " + color + ", 30, 0.7, 0, 0);");
        });

        box.setOnMouseExited(e -> {
            scaleDown.play();
            box.setStyle(String.format("""
                -fx-background-color: %s;
                -fx-background-radius: 20;
                -fx-cursor: hand;
                -fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.5), 15, 0.3, 0, 4);
            """, color));
        });

        box.setOnMouseClicked(e -> action.run());

        return box;
    }

    private GridPane createQuickStatsGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(20);
        grid.setVgap(20);
        grid.setAlignment(Pos.CENTER);
        grid.setPadding(new Insets(15));

        // STAT CARDS
        grid.add(createStatCard("🎯", "Tổng trận", "0", "#2196F3"), 0, 0);
        grid.add(createStatCard("🏅", "Thắng", "0", "#4CAF50"), 1, 0);
        grid.add(createStatCard("💔", "Thua", "0", "#f44336"), 2, 0);
        grid.add(createStatCard("🔥", "Chuỗi thắng", "0", "#FF9800"), 3, 0);

        return grid;
    }

    private VBox createStatCard(String icon, String label, String value, String color) {
        VBox card = new VBox(8);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(20));
        card.setPrefWidth(150);
        card.setPrefHeight(110);
        card.setStyle("""
            -fx-background-color: rgba(255, 255, 255, 0.05);
            -fx-background-radius: 15;
            -fx-border-color: rgba(255, 255, 255, 0.1);
            -fx-border-width: 1;
            -fx-border-radius: 15;
        """);

        Label iconLabel = new Label(icon);
        iconLabel.setFont(Font.font(32));

        Label titleLabel = new Label(label);
        titleLabel.setFont(Font.font("Arial", FontWeight.NORMAL, 13));
        titleLabel.setTextFill(Color.web("#B0BEC5"));

        Label valueLabel = new Label(value);
        valueLabel.setFont(Font.font("Arial", FontWeight.BOLD, 26));
        valueLabel.setTextFill(Color.web(color));

        card.getChildren().addAll(iconLabel, titleLabel, valueLabel);
        return card;
    }

    private Button createGlassButton(String text, String color) {
        Button btn = new Button(text);
        btn.setFont(Font.font("Arial", FontWeight.BOLD, 16));
        btn.setPadding(new Insets(12, 30, 12, 30));
        btn.setStyle(String.format("""
            -fx-background-color: %s;
            -fx-text-fill: white;
            -fx-background-radius: 25;
            -fx-cursor: hand;
            -fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.3), 10, 0.3, 0, 3);
        """, color));

        btn.setOnMouseEntered(e -> btn.setScaleX(1.05));
        btn.setOnMouseEntered(e -> btn.setScaleY(1.05));
        btn.setOnMouseExited(e -> btn.setScaleX(1.0));
        btn.setOnMouseExited(e -> btn.setScaleY(1.0));

        return btn;
    }

    private Pane createParticlesEffect() {
        Pane pane = new Pane();
        pane.setMouseTransparent(true);

        for (int i = 0; i < 20; i++) {
            Circle particle = new Circle(Math.random() * 2 + 1, Color.web("#00d2ff", 0.3));
            particle.layoutXProperty().bind(widthProperty().multiply(Math.random()));
            particle.layoutYProperty().bind(heightProperty().multiply(Math.random()));

            TranslateTransition tt = new TranslateTransition(Duration.seconds(8 + Math.random() * 8), particle);
            tt.setByY(-400);
            tt.setCycleCount(Timeline.INDEFINITE);
            tt.setAutoReverse(false);
            tt.play();

            FadeTransition ft = new FadeTransition(Duration.seconds(2.5), particle);
            ft.setFromValue(0.0);
            ft.setToValue(0.5);
            ft.setCycleCount(Timeline.INDEFINITE);
            ft.setAutoReverse(true);
            ft.play();

            pane.getChildren().add(particle);
        }

        return pane;
    }

    private void loadUserStats() {
        app.getClient().send("GET_MY_STATS", new JsonObject());

        app.getClient().addHandler("MY_STATS", msg -> {
            JsonObject stats = msg.getAsJsonObject("payload");

            Platform.runLater(() -> {
                int points = stats.get("currentPoints").getAsInt();
                int wins = stats.get("wins").getAsInt();
                int losses = stats.get("losses").getAsInt();
                int total = stats.get("totalMatches").getAsInt();
                int streak = stats.get("winStreak").getAsInt();
                double winRate = stats.get("winRate").getAsDouble();
                String tier = stats.get("tier").getAsString();
                String tierIcon = stats.get("tierIcon").getAsString();

                // UPDATE UI
                tierLabel.setText(tierIcon + " " + tier);
                pointsLabel.setText(points + " Điểm");
                winRateLabel.setText(String.format("Thắng: %d | Thua: %d | Tỷ lệ: %.1f%%", wins, losses, winRate));

                // ⭐ SỬA: Tìm đúng GridPane trong hierarchy
                // getChildren().get(2) = ScrollPane
                ScrollPane scrollPane = (ScrollPane) getChildren().get(2);
                HBox centerWrapper = (HBox) scrollPane.getContent();
                VBox mainContent = (VBox) centerWrapper.getChildren().get(0);
                GridPane grid = (GridPane) mainContent.getChildren().get(3);

                updateStatCard(grid, 0, 0, String.valueOf(total));
                updateStatCard(grid, 1, 0, String.valueOf(wins));
                updateStatCard(grid, 2, 0, String.valueOf(losses));
                updateStatCard(grid, 3, 0, String.valueOf(streak));
            });
        });
    }

    private void updateStatCard(GridPane grid, int col, int row, String value) {
        VBox card = (VBox) grid.getChildren().get(row * 4 + col);
        Label valueLabel = (Label) card.getChildren().get(2);
        valueLabel.setText(value);
    }

    private void startAnimations() {
        // PULSE ANIMATION CHO STATS CARD
        ScaleTransition pulse = new ScaleTransition(Duration.seconds(2), statsCard);
        pulse.setFromX(1.0);
        pulse.setFromY(1.0);
        pulse.setToX(1.02);
        pulse.setToY(1.02);
        pulse.setCycleCount(Timeline.INDEFINITE);
        pulse.setAutoReverse(true);
        pulse.play();
    }

    private void showLoadingOverlay(String message) {
        VBox overlay = new VBox(20);
        overlay.setAlignment(Pos.CENTER);
        overlay.setStyle("-fx-background-color: rgba(0, 0, 0, 0.8);");
        overlay.prefWidthProperty().bind(widthProperty());
        overlay.prefHeightProperty().bind(heightProperty());

        ProgressIndicator spinner = new ProgressIndicator();
        spinner.setPrefSize(80, 80);

        Label loadingLabel = new Label(message);
        loadingLabel.setFont(Font.font("Arial", FontWeight.BOLD, 24));
        loadingLabel.setTextFill(Color.WHITE);

        overlay.getChildren().addAll(spinner, loadingLabel);
        getChildren().add(overlay);

        // TỰ ĐỘNG XÓA SAU 5 GIÂY (timeout)
        PauseTransition timeout = new PauseTransition(Duration.seconds(5));
        timeout.setOnFinished(e -> getChildren().remove(overlay));
        timeout.play();
    }
}