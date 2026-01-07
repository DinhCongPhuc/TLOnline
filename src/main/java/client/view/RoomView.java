package main.java.client.view;

import javafx.animation.*;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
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
import main.java.client.controller.RoomController;

import java.util.List;
import java.util.Map;

public class RoomView extends StackPane {

    private final RoomController controller;
    private final AppController app;

    private TextField roomIdField;
    private ComboBox<Integer> playerCountBox;
    private Button createBtn;
    private Button joinBtn;
    private TextField joinRoomField;
    private Button readyBtn;

    private ListView<HBox> playerListView;
    private Label roomInfoLabel;
    private Label statusLabel;

    private boolean isJoining = false;
    private boolean isReady = false;

    public RoomView(RoomController controller, AppController app) {
        this.controller = controller;
        this.app = app;

        buildUI();
    }

    private void buildUI() {
        // ===== BACKGROUND =====
        Rectangle background = new Rectangle();
        LinearGradient gradient = new LinearGradient(
                0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#1a1a2e")),
                new Stop(0.5, Color.web("#16213e")),
                new Stop(1, Color.web("#0f3460"))
        );
        background.setFill(gradient);
        background.widthProperty().bind(widthProperty());
        background.heightProperty().bind(heightProperty());

        // ===== PARTICLES =====
        Pane particlesPane = createParticles();

        // ===== MAIN CONTENT =====
        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background: transparent; -fx-background-color: transparent;");
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);

        VBox mainContent = new VBox(25);
        mainContent.setAlignment(Pos.TOP_CENTER);
        mainContent.setPadding(new Insets(30, 50, 30, 50));
        mainContent.setMaxWidth(1000);

        // HEADER
        HBox header = createHeader();

        // CREATE ROOM SECTION
        VBox createSection = createRoomSection();

        // JOIN ROOM SECTION
        VBox joinSection = joinRoomSection();

        // ROOM INFO & PLAYERS
        VBox roomInfoSection = createRoomInfoSection();

        mainContent.getChildren().addAll(header, createSection, joinSection, roomInfoSection);

        HBox centerWrapper = new HBox(mainContent);
        centerWrapper.setAlignment(Pos.TOP_CENTER);
        scrollPane.setContent(centerWrapper);

        getChildren().addAll(background, particlesPane, scrollPane);
    }

    private HBox createHeader() {
        // BACK BUTTON
        Button btnBack = createStyledButton("← QUAY LẠI", "#f44336", 16);
        btnBack.setOnAction(e -> app.showDashboard(app.getCurrentUsername()));

        // TITLE
        Label title = new Label("🎮 PHÒNG CHƠI");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 36));
        title.setTextFill(Color.WHITE);

        DropShadow glow = new DropShadow(25, Color.web("#00d2ff"));
        glow.setSpread(0.6);
        title.setEffect(glow);

        // ⭐ SỬA: Tạo spacer riêng biệt cho mỗi vị trí
        Region spacer1 = new Region();
        HBox.setHgrow(spacer1, Priority.ALWAYS);

        Region spacer2 = new Region();
        HBox.setHgrow(spacer2, Priority.ALWAYS);

        HBox header = new HBox(20, btnBack, spacer1, title, spacer2);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(10));

        return header;
    }

    private VBox createRoomSection() {
        VBox section = new VBox(20);
        section.setAlignment(Pos.CENTER);
        section.setPadding(new Insets(35));
        section.setMaxWidth(700);
        section.setStyle("""
            -fx-background-color: rgba(255, 255, 255, 0.05);
            -fx-background-radius: 25;
            -fx-border-color: rgba(0, 210, 255, 0.3);
            -fx-border-width: 2;
            -fx-border-radius: 25;
            -fx-effect: dropshadow(gaussian, rgba(0, 210, 255, 0.3), 20, 0.4, 0, 0);
        """);

        // TITLE
        Label sectionTitle = new Label("✨ TẠO PHÒNG MỚI");
        sectionTitle.setFont(Font.font("Arial", FontWeight.BOLD, 24));
        sectionTitle.setTextFill(Color.web("#00d2ff"));

        // ROOM ID INPUT
        VBox roomIdBox = new VBox(8);
        Label roomIdLabel = new Label("🆔 Mã phòng (để trống = tự động):");
        roomIdLabel.setFont(Font.font("Arial", FontWeight.NORMAL, 14));
        roomIdLabel.setTextFill(Color.web("#B0BEC5"));

        roomIdField = new TextField();
        roomIdField.setPromptText("Nhập mã phòng tùy chỉnh...");
        roomIdField.setPrefHeight(45);
        roomIdField.setStyle("""
            -fx-background-color: rgba(255, 255, 255, 0.1);
            -fx-text-fill: white;
            -fx-prompt-text-fill: rgba(255, 255, 255, 0.4);
            -fx-font-size: 16;
            -fx-background-radius: 12;
            -fx-border-color: rgba(0, 210, 255, 0.3);
            -fx-border-width: 1;
            -fx-border-radius: 12;
            -fx-padding: 10;
        """);

        roomIdBox.getChildren().addAll(roomIdLabel, roomIdField);

        // PLAYER COUNT SELECTOR
        VBox playerCountBox = new VBox(8);
        Label playerCountLabel = new Label("👥 Số người chơi:");
        playerCountLabel.setFont(Font.font("Arial", FontWeight.NORMAL, 14));
        playerCountLabel.setTextFill(Color.web("#B0BEC5"));

        HBox playerButtons = new HBox(15);
        playerButtons.setAlignment(Pos.CENTER);

        ToggleGroup playerGroup = new ToggleGroup();

        for (int i = 2; i <= 4; i++) {
            ToggleButton btn = createPlayerCountButton(i, playerGroup);
            playerButtons.getChildren().add(btn);
            if (i == 4) btn.setSelected(true); // Default 4 người
        }

        this.playerCountBox = new ComboBox<>();
        this.playerCountBox.getItems().addAll(2, 3, 4);
        this.playerCountBox.setValue(4);
        this.playerCountBox.setVisible(false); // Ẩn đi, dùng ToggleButton thay thế

        playerCountBox.getChildren().addAll(playerCountLabel, playerButtons);

        // CREATE BUTTON
        createBtn = createGradientButton("🚀 TẠO PHÒNG & CHƠI NGAY",
                "linear-gradient(to right, #4CAF50, #45a049)");
        createBtn.setPrefWidth(400);
        createBtn.setPrefHeight(55);

        createBtn.setOnAction(e -> {
            String roomId = roomIdField.getText().trim();
            if (roomId.isEmpty()) {
                roomId = "room-" + System.currentTimeMillis();
            }

            // Lấy số người từ ToggleButton
            int maxPlayers = ((ToggleButton) playerGroup.getSelectedToggle()).getUserData() != null
                    ? (int) ((ToggleButton) playerGroup.getSelectedToggle()).getUserData()
                    : 4;

            this.playerCountBox.setValue(maxPlayers);
            controller.createRoom(roomId, maxPlayers);

            createBtn.setText("⏳ Đang tạo...");
            createBtn.setDisable(true);
        });

        section.getChildren().addAll(sectionTitle, roomIdBox, playerCountBox, createBtn);
        return section;
    }

    private ToggleButton createPlayerCountButton(int count, ToggleGroup group) {
        ToggleButton btn = new ToggleButton(count + " người");
        btn.setToggleGroup(group);
        btn.setUserData(count);
        btn.setPrefWidth(120);
        btn.setPrefHeight(50);
        btn.setFont(Font.font("Arial", FontWeight.BOLD, 16));

        btn.setStyle("""
            -fx-background-color: rgba(255, 255, 255, 0.1);
            -fx-text-fill: white;
            -fx-background-radius: 12;
            -fx-border-color: rgba(0, 210, 255, 0.3);
            -fx-border-width: 2;
            -fx-border-radius: 12;
            -fx-cursor: hand;
        """);

        btn.selectedProperty().addListener((obs, old, selected) -> {
            if (selected) {
                btn.setStyle("""
                    -fx-background-color: linear-gradient(to right, #00d2ff, #3a7bd5);
                    -fx-text-fill: white;
                    -fx-background-radius: 12;
                    -fx-border-color: #00d2ff;
                    -fx-border-width: 2;
                    -fx-border-radius: 12;
                    -fx-effect: dropshadow(gaussian, #00d2ff, 15, 0.6, 0, 0);
                """);
            } else {
                btn.setStyle("""
                    -fx-background-color: rgba(255, 255, 255, 0.1);
                    -fx-text-fill: white;
                    -fx-background-radius: 12;
                    -fx-border-color: rgba(0, 210, 255, 0.3);
                    -fx-border-width: 2;
                    -fx-border-radius: 12;
                    -fx-cursor: hand;
                """);
            }
        });

        return btn;
    }

    private VBox joinRoomSection() {
        VBox section = new VBox(20);
        section.setAlignment(Pos.CENTER);
        section.setPadding(new Insets(35));
        section.setMaxWidth(700);
        section.setStyle("""
            -fx-background-color: rgba(255, 255, 255, 0.05);
            -fx-background-radius: 25;
            -fx-border-color: rgba(255, 152, 0, 0.3);
            -fx-border-width: 2;
            -fx-border-radius: 25;
            -fx-effect: dropshadow(gaussian, rgba(255, 152, 0, 0.3), 20, 0.4, 0, 0);
        """);

        Label sectionTitle = new Label("🚪 THAM GIA PHÒNG");
        sectionTitle.setFont(Font.font("Arial", FontWeight.BOLD, 24));
        sectionTitle.setTextFill(Color.web("#FF9800"));

        VBox joinBox = new VBox(8);
        Label joinLabel = new Label("🔑 Nhập mã phòng:");
        joinLabel.setFont(Font.font("Arial", FontWeight.NORMAL, 14));
        joinLabel.setTextFill(Color.web("#B0BEC5"));

        joinRoomField = new TextField();
        joinRoomField.setPromptText("Ví dụ: room-12345");
        joinRoomField.setPrefHeight(45);
        joinRoomField.setStyle("""
            -fx-background-color: rgba(255, 255, 255, 0.1);
            -fx-text-fill: white;
            -fx-prompt-text-fill: rgba(255, 255, 255, 0.4);
            -fx-font-size: 16;
            -fx-background-radius: 12;
            -fx-border-color: rgba(255, 152, 0, 0.3);
            -fx-border-width: 1;
            -fx-border-radius: 12;
            -fx-padding: 10;
        """);

        joinBox.getChildren().addAll(joinLabel, joinRoomField);

        joinBtn = createGradientButton("🎯 VÀO PHÒNG",
                "linear-gradient(to right, #FF9800, #F57C00)");
        joinBtn.setPrefWidth(400);
        joinBtn.setPrefHeight(55);

        joinBtn.setOnAction(e -> {
            if (isJoining) return;

            String roomId = joinRoomField.getText().trim();
            if (roomId.isEmpty()) {
                showAlert("⚠️ Vui lòng nhập mã phòng!", Alert.AlertType.WARNING);
                return;
            }

            isJoining = true;
            joinBtn.setText("⏳ Đang vào...");
            joinBtn.setDisable(true);
            controller.joinRoom(roomId);
        });

        section.getChildren().addAll(sectionTitle, joinBox, joinBtn);
        return section;
    }

    private VBox createRoomInfoSection() {
        VBox section = new VBox(20);
        section.setAlignment(Pos.CENTER);
        section.setPadding(new Insets(35));
        section.setMaxWidth(700);
        section.setStyle("""
            -fx-background-color: rgba(255, 255, 255, 0.05);
            -fx-background-radius: 25;
            -fx-border-color: rgba(76, 175, 80, 0.3);
            -fx-border-width: 2;
            -fx-border-radius: 25;
            -fx-effect: dropshadow(gaussian, rgba(76, 175, 80, 0.3), 20, 0.4, 0, 0);
        """);

        // ROOM INFO
        roomInfoLabel = new Label("📍 Đang chờ tạo/vào phòng...");
        roomInfoLabel.setFont(Font.font("Arial", FontWeight.BOLD, 20));
        roomInfoLabel.setTextFill(Color.web("#4CAF50"));

        // STATUS
        statusLabel = new Label("⏳ Chờ người chơi...");
        statusLabel.setFont(Font.font("Arial", FontWeight.NORMAL, 16));
        statusLabel.setTextFill(Color.web("#B0BEC5"));

        // PLAYER LIST
        Label playersTitle = new Label("👥 Người chơi trong phòng:");
        playersTitle.setFont(Font.font("Arial", FontWeight.BOLD, 18));
        playersTitle.setTextFill(Color.WHITE);

        playerListView = new ListView<>();
        playerListView.setPrefHeight(200);
        playerListView.setStyle("""
            -fx-background-color: rgba(0, 0, 0, 0.3);
            -fx-background-radius: 15;
            -fx-border-color: rgba(255, 255, 255, 0.1);
            -fx-border-width: 1;
            -fx-border-radius: 15;
        """);

        // READY BUTTON
        readyBtn = createGradientButton("✅ SẴN SÀNG",
                "linear-gradient(to right, #4CAF50, #45a049)");
        readyBtn.setPrefWidth(400);
        readyBtn.setPrefHeight(55);
        readyBtn.setOnAction(e -> toggleReady());

        section.getChildren().addAll(roomInfoLabel, statusLabel, playersTitle, playerListView, readyBtn);
        return section;
    }

    private void toggleReady() {
        isReady = !isReady;
        if (isReady) {
            readyBtn.setText("✅ ĐÃ SẴN SÀNG");
            readyBtn.setStyle("""
                -fx-background-color: linear-gradient(to right, #4CAF50, #45a049);
                -fx-text-fill: white;
                -fx-font-size: 20;
                -fx-font-weight: bold;
                -fx-background-radius: 15;
                -fx-cursor: hand;
                -fx-effect: dropshadow(gaussian, #4CAF50, 25, 0.7, 0, 0);
            """);
            controller.ready();
        } else {
            readyBtn.setText("✅ SẴN SÀNG");
            readyBtn.setStyle("""
                -fx-background-color: linear-gradient(to right, #757575, #616161);
                -fx-text-fill: white;
                -fx-font-size: 20;
                -fx-font-weight: bold;
                -fx-background-radius: 15;
                -fx-cursor: hand;
            """);
        }
    }

    public void updateRoomPlayers(List<Map<String, Object>> players, String roomId) {
        Platform.runLater(() -> {
            playerListView.getItems().clear();

            int readyCount = 0;
            for (Map<String, Object> p : players) {
                String name = (String) p.get("name");
                boolean ready = (Boolean) p.get("ready");

                HBox playerRow = createPlayerRow(name, ready);
                playerListView.getItems().add(playerRow);

                if (ready) readyCount++;
            }

            roomInfoLabel.setText("📍 Phòng: " + roomId);
            statusLabel.setText(String.format("👥 %d/%d người | ✅ %d/%d sẵn sàng",
                    players.size(), 4, readyCount, 4));

            if (players.size() == 4 && readyCount == 4) {
                readyBtn.setText("⏳ Đang bắt đầu...");
                readyBtn.setDisable(true);
            }
        });
    }

    private HBox createPlayerRow(String name, boolean ready) {
        HBox row = new HBox(15);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(12, 20, 12, 20));
        row.setStyle("""
            -fx-background-color: #2E2E2E;
            -fx-background-radius: 12;
        """);



        // AVATAR
        Circle avatar = new Circle(20);
        avatar.setFill(Color.web(ready ? "#4CAF50" : "#757575"));

        // NAME
        Label nameLabel = new Label(name);
        nameLabel.setFont(Font.font("Arial", FontWeight.BOLD, 16));
        nameLabel.setTextFill(Color.WHITE);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // STATUS
        Label statusBadge = new Label(ready ? "✅ SẴN SÀNG" : "⏳ CHỜ");
        statusBadge.setFont(Font.font("Arial", FontWeight.BOLD, 14));
        statusBadge.setTextFill(ready ? Color.web("#4CAF50") : Color.web("#FF9800"));
        statusBadge.setPadding(new Insets(5, 15, 5, 15));
        statusBadge.setStyle(String.format("""
            -fx-background-color: %s;
            -fx-background-radius: 20;
        """, ready ? "rgba(76, 175, 80, 0.2)" : "rgba(255, 152, 0, 0.2)"));

        row.getChildren().addAll(avatar, nameLabel, spacer, statusBadge);
        return row;
    }

    public void showError(String message) {
        Platform.runLater(() -> {
            showAlert("❌ " + message, Alert.AlertType.ERROR);

            joinBtn.setText("🎯 VÀO PHÒNG");
            joinBtn.setDisable(false);
            isJoining = false;

            createBtn.setText("🚀 TẠO PHÒNG & CHƠI NGAY");
            createBtn.setDisable(false);
        });
    }

    public void setRoomId(String id) {
        roomIdField.setText(id);
    }

    // ===== HELPER METHODS =====

    private Button createStyledButton(String text, String color, int fontSize) {
        Button btn = new Button(text);
        btn.setFont(Font.font("Arial", FontWeight.BOLD, fontSize));
        btn.setPadding(new Insets(12, 25, 12, 25));
        btn.setStyle(String.format("""
            -fx-background-color: %s;
            -fx-text-fill: white;
            -fx-background-radius: 12;
            -fx-cursor: hand;
            -fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.3), 10, 0.3, 0, 3);
        """, color));

        btn.setOnMouseEntered(e -> {
            btn.setScaleX(1.05);
            btn.setScaleY(1.05);
        });
        btn.setOnMouseExited(e -> {
            btn.setScaleX(1.0);
            btn.setScaleY(1.0);
        });

        return btn;
    }

    private Button createGradientButton(String text, String gradient) {
        Button btn = new Button(text);
        btn.setFont(Font.font("Arial", FontWeight.BOLD, 20));
        btn.setTextFill(Color.WHITE);
        btn.setPadding(new Insets(15, 40, 15, 40));
        btn.setStyle(String.format("""
            -fx-background-color: %s;
            -fx-background-radius: 15;
            -fx-cursor: hand;
            -fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.4), 15, 0.4, 0, 4);
        """, gradient));

        ScaleTransition scaleUp = new ScaleTransition(Duration.millis(150), btn);
        scaleUp.setToX(1.05);
        scaleUp.setToY(1.05);

        ScaleTransition scaleDown = new ScaleTransition(Duration.millis(150), btn);
        scaleDown.setToX(1.0);
        scaleDown.setToY(1.0);

        btn.setOnMouseEntered(e -> scaleUp.play());
        btn.setOnMouseExited(e -> scaleDown.play());

        return btn;
    }

    private Pane createParticles() {
        Pane pane = new Pane();
        pane.setMouseTransparent(true);

        for (int i = 0; i < 15; i++) {
            Circle particle = new Circle(Math.random() * 2 + 1, Color.web("#00d2ff", 0.3));
            particle.layoutXProperty().bind(widthProperty().multiply(Math.random()));
            particle.layoutYProperty().bind(heightProperty().multiply(Math.random()));

            TranslateTransition tt = new TranslateTransition(Duration.seconds(8 + Math.random() * 6), particle);
            tt.setByY(-350);
            tt.setCycleCount(Timeline.INDEFINITE);
            tt.play();

            pane.getChildren().add(particle);
        }

        return pane;
    }

    private void showAlert(String message, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle("Thông báo");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public VBox getRoot() {
        // ⭐ SỬA: Trả về chính StackPane này, không wrap
        VBox wrapper = new VBox();
        wrapper.getChildren().add(this);
        VBox.setVgrow(this, Priority.ALWAYS);
        return wrapper;
    }
}