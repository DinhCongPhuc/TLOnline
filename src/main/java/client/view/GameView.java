package main.java.client.view;

import javafx.animation.*;
import javafx.application.Platform;
import main.java.client.controller.GameController;
import main.java.client.view.component.*;
import javafx.scene.layout.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.util.Duration;
import com.google.gson.JsonObject;
import javafx.geometry.Bounds;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class GameView {

    private final StackPane root = new StackPane();
    private final PlayerBox[] players = new PlayerBox[4];
    private int myIndex = 0;

    private final HandPane hand = new HandPane();
    private final CenterPlay center = new CenterPlay();

    private final Button btPlay = new Button("Đánh");
    private final Button btPass = new Button("Bỏ lượt");

    private final GameController controller;

    private StackPane startOverlay;
    private Button btnStartGame;
    private Label lblWaiting;

    private StackPane gameOverOverlay;
    private Label lblWinner;
    private Button btnPlayAgain;
    private Button btnExitRoom; // ⭐ NÚT THOÁT TRONG GAME OVER
    private Label lblReadyStatus;
    private StackPane quickPlayOverlay;
    private Label lblQuickPlayMessage;
    private Button btnQuickPlayStart;
    private int maxPlayers = 4;
    private Label lblPlayerCountInOverlay;
    private Label lblPlayerCount;

    // ⭐ CHAT COMPONENTS
    private VBox chatBox;
    private javafx.scene.control.TextArea chatDisplay;
    private javafx.scene.control.TextField chatInput;
    private Button btnChat;
    private boolean isChatVisible = false;

    // ⭐ THÊM VÀO CLASS GameView - CÁC BIẾN TOÀN CỤC
    private double dragOffsetX;
    private double dragOffsetY;
    private boolean isDragging = false;

    public GameView(GameController controller) {
        this.controller = controller;
        buildUI();
        setupActions();

        createStartOverlay();
        createGameOverOverlay();
        createQuickPlayOverlay();
        createChatBox(); // ⭐ THÊM CHAT
    }

    private void buildUI() {
        root.getStylesheets().add(getClass().getResource("/styles/game.css").toExternalForm());
        root.getStyleClass().add("game-root");

        // Tạo 4 ghế chơi
        for (int i = 0; i < 4; i++) {
            players[i] = new PlayerBox();
        }

        // === TOP ===
        VBox topBox = new VBox(10, players[2]);
        topBox.setAlignment(Pos.CENTER);
        topBox.setPadding(new Insets(20, 0, 0, 0));

        // === LEFT ===
        VBox leftBox = new VBox(players[1]);
        leftBox.setAlignment(Pos.CENTER);
        leftBox.setPadding(new Insets(0, 0, 0, 20));

        // === RIGHT ===
        VBox rightBox = new VBox(players[3]);
        rightBox.setAlignment(Pos.CENTER);
        rightBox.setPadding(new Insets(0, 20, 0, 0));

        // === CENTER ===
        center.setPadding(new Insets(50));
        center.setMaxWidth(600);
        center.setMaxHeight(400);

        // === BOTTOM - MÌNH ===
        BorderPane bottomSection = new BorderPane();
        bottomSection.setPadding(new Insets(10, 30, 20, 30));

        // Avatar + tên mình
        bottomSection.setLeft(players[0]);
        BorderPane.setAlignment(players[0], Pos.BOTTOM_LEFT);
        BorderPane.setMargin(players[0], new Insets(0, 0, 5, 10));

        // Nút Đánh + Bỏ lượt
        HBox actionButtons = new HBox(30, btPass, btPlay);
        actionButtons.setAlignment(Pos.CENTER);
        actionButtons.setPadding(new Insets(0, 0, 15, 0));
        btPass.setId("passBtn");
        btPlay.setId("playBtn");

        VBox bottomCenter = new VBox(15, actionButtons, hand);
        bottomCenter.setAlignment(Pos.BOTTOM_CENTER);

        bottomSection.setCenter(bottomCenter);

        // Tăng kích thước tay bài
        hand.setMinHeight(220);
        hand.setMaxHeight(260);
        hand.setPrefHeight(240);

        // Ban đầu tắt nút
        btPlay.setDisable(true);
        btPass.setDisable(true);

        // === BỐC TOÀN BỘ GIAO DIỆN ===
        BorderPane gameLayout = new BorderPane();
        gameLayout.setTop(topBox);
        gameLayout.setLeft(leftBox);
        gameLayout.setRight(rightBox);
        gameLayout.setCenter(center);
        gameLayout.setBottom(bottomSection);
        gameLayout.setMaxWidth(1400);
        StackPane wrapper = new StackPane(gameLayout);
        wrapper.setAlignment(Pos.CENTER);

        // ⭐ NÚT CHAT Ở GÓC DƯỚI PHẢI
        btnChat = new Button("💬");
        btnChat.setId("chatBtn");
        btnChat.setStyle("-fx-font-size: 24px; -fx-background-color: #3b82f6; " +
                "-fx-text-fill: white; -fx-padding: 15; -fx-background-radius: 50%; " +
                "-fx-cursor: hand; -fx-min-width: 60; -fx-min-height: 60;");

        // ⭐ THÊM KHẢ NĂNG KÉO THẢ
        makeDraggable(btnChat);

        // Đặt vị trí ban đầu bằng TranslateX/Y thay vì Margin
        btnChat.setTranslateX(0);
        btnChat.setTranslateY(0);

        StackPane.setAlignment(btnChat, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(btnChat, new Insets(0, 30, 30, 0));

        root.getChildren().addAll(gameLayout, btnChat);
    }

    private void setupActions() {
        btPlay.setOnAction(e -> {
            List<String> selected = hand.getSelected();
            if (selected.isEmpty()) {
                showTempMessage("Chưa chọn bài!", "#f44336");
            } else {
                controller.playCards(selected);
            }
        });

        btPass.setOnAction(e -> controller.pass());
    }

    // ============= CÁC METHOD KHÁC GIỮ NGUYÊN =============

    public HandPane getHandPane() { return hand; }

    public void setHand(List<String> cards) {
        hand.setHand(new ArrayList<>(cards));
    }

    public void showLastPlay(List<String> codes) {
        center.showCards(codes);
    }

    public void updatePlayerCardCounts(JsonObject handSizes) {
        String[] positions = {"p1", "p2", "p3", "p4"};

        for (int serverIdx = 0; serverIdx < maxPlayers; serverIdx++) {
            String key = positions[serverIdx];
            if (!handSizes.has(key)) continue;

            int count = handSizes.get(key).getAsInt();

            int displayIdx;
            if (maxPlayers == 2) {
                int relativePos = (serverIdx - myIndex + maxPlayers) % maxPlayers;
                displayIdx = (relativePos == 0) ? 0 : 2;
            } else if (maxPlayers == 3) {
                displayIdx = (serverIdx - myIndex + maxPlayers) % maxPlayers;
            } else {
                displayIdx = (serverIdx - myIndex + 4) % 4;
            }

            players[displayIdx].updateCardCount(count);
        }
    }

    public void highlightCurrentPlayer(String currentPlayerId) {
        for (PlayerBox p : players) p.endTurn();

        if (currentPlayerId == null || currentPlayerId.isEmpty()) {
            btPlay.setDisable(true);
            btPass.setDisable(true);
            hand.highlightMyTurn(false);
            return;
        }

        int serverIndex = switch (currentPlayerId) {
            case "p1" -> 0;
            case "p2" -> 1;
            case "p3" -> 2;
            case "p4" -> 3;
            default -> -1;
        };

        if (serverIndex == -1) {
            btPlay.setDisable(true);
            btPass.setDisable(true);
            hand.highlightMyTurn(false);
            return;
        }

        int displayIndex;
        if (maxPlayers == 2) {
            int relativePos = (serverIndex - myIndex + maxPlayers) % maxPlayers;
            displayIndex = (relativePos == 0) ? 0 : 2;
        } else if (maxPlayers == 3) {
            displayIndex = (serverIndex - myIndex + maxPlayers) % maxPlayers;
        } else {
            displayIndex = (serverIndex - myIndex + 4) % 4;
        }

        players[displayIndex].startTurn(30);

        boolean isMyTurn = (serverIndex == myIndex);
        btPlay.setDisable(!isMyTurn);
        btPass.setDisable(!isMyTurn);
        hand.highlightMyTurn(isMyTurn);
    }

    public void setPlayersAndMyPosition(List<String> playerNames, String myPositionId) {
        int newMyIndex = switch (myPositionId) {
            case "p1" -> 0;
            case "p2" -> 1;
            case "p3" -> 2;
            case "p4" -> 3;
            default -> 0;
        };

        this.myIndex = newMyIndex;
        this.maxPlayers = playerNames.size();

        for (int i = 0; i < 4; i++) {
            players[i].setVisible(false);
        }

        if (maxPlayers == 2) {
            for (int displayIdx = 0; displayIdx < 2; displayIdx++) {
                int actualDisplayIdx = (displayIdx == 0) ? 0 : 2;
                int serverIdx = (displayIdx + newMyIndex) % maxPlayers;

                String name = serverIdx < playerNames.size() ? playerNames.get(serverIdx) : "Đang chờ...";
                players[actualDisplayIdx].setPlayer(name, "/assets/avatar.jpg");
                players[actualDisplayIdx].setVisible(true);
            }
        }
        else if (maxPlayers == 3) {
            for (int displayIdx = 0; displayIdx < 3; displayIdx++) {
                int actualDisplayIdx = displayIdx;
                int serverIdx = (displayIdx + newMyIndex) % maxPlayers;

                String name = serverIdx < playerNames.size() ? playerNames.get(serverIdx) : "Đang chờ...";
                players[actualDisplayIdx].setPlayer(name, "/assets/avatar.jpg");
                players[actualDisplayIdx].setVisible(true);
            }
        }
        else {
            for (int displayIdx = 0; displayIdx < 4; displayIdx++) {
                int serverIdx = (displayIdx + newMyIndex) % maxPlayers;
                String name = serverIdx < playerNames.size() ? playerNames.get(serverIdx) : "Đang chờ...";
                players[displayIdx].setPlayer(name, "/assets/avatar.jpg");
                players[displayIdx].setVisible(true);
            }
        }
    }

    public void clearSelection() {
        hand.clearSelection();
    }

    public void showTempMessage(String text, String color) {
        Label msg = new Label(text);
        msg.setStyle("-fx-font-size: 20; -fx-font-weight: bold; " +
                "-fx-text-fill: " + color + "; " +
                "-fx-background-color: rgba(0,0,0,0.7); " +
                "-fx-padding: 12 24; -fx-background-radius: 30;");

        StackPane overlay = new StackPane(msg);
        overlay.setAlignment(Pos.TOP_CENTER);
        overlay.setPadding(new Insets(80, 0, 0, 0));
        overlay.setMouseTransparent(true);

        root.getChildren().add(overlay);

        PauseTransition delay = new PauseTransition(Duration.seconds(2.5));
        delay.setOnFinished(e -> root.getChildren().remove(overlay));
        delay.play();
    }

    public void showGameEnd(String winner, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Kết thúc ván");
        alert.setHeaderText("Chúc mừng " + winner + " đã thắng!");
        alert.setContentText(message);
        alert.showAndWait();
    }

    public void showNewRound(String message) {
        showTempMessage(message, "#FF9800");
        center.clear();
    }

    public void removePlayedCards(List<String> cards) {
        hand.removeCards(cards);
    }

    public void updateButtons(boolean enable) {
        btPlay.setDisable(!enable);
        btPass.setDisable(!enable);
    }

    public void showMessage(String text) {
        String color = text.contains("thành công") || text.contains("Đánh") ? "#4CAF50" : "#f44336";
        showTempMessage(text, color);
    }

    public void playCardsWithAnimation(List<String> cardCodes, String currentPlayerId) {
        if (cardCodes == null || cardCodes.isEmpty()) return;

        Pane overlay = new Pane();
        overlay.setMouseTransparent(true);
        root.getChildren().add(overlay);

        List<CardNode> flyingCards = new ArrayList<>();
        for (String code : cardCodes) {
            CardNode card = new CardNode(code, 70, 95);
            card.setScaleX(0.8);
            card.setScaleY(0.8);
            flyingCards.add(card);
            overlay.getChildren().add(card);
        }

        double startX, startY;
        boolean isMe = currentPlayerId.equals(controller.getMyPosition());

        if (isMe) {
            startX = root.getWidth() / 2 - (cardCodes.size() * 50);
            startY = root.getHeight() - 220;
        } else {
            int serverIndex = switch (currentPlayerId) {
                case "p1" -> 0;
                case "p2" -> 1;
                case "p3" -> 2;
                case "p4" -> 3;
                default -> 0;
            };
            int displayIndex = (serverIndex - myIndex + 4) % 4;
            Bounds bounds = players[displayIndex].localToScene(players[displayIndex].getBoundsInLocal());
            startX = bounds.getMinX() + 50;
            startY = bounds.getMinY() + 50;
        }

        double centerX = root.getWidth() / 2 - (cardCodes.size() * 80 / 2);
        double centerY = root.getHeight() / 2 - 80;

        final int[] finishedCount = {0};

        for (int i = 0; i < flyingCards.size(); i++) {
            CardNode card = flyingCards.get(i);
            double fromX = startX + i * 60;
            double fromY = startY;
            double toX = centerX + i * 80;
            double toY = centerY;

            card.setLayoutX(fromX);
            card.setLayoutY(fromY);
            card.setRotate(Math.random() * 40 - 20);

            TranslateTransition fly = new TranslateTransition(Duration.millis(650), card);
            fly.setToX(toX - fromX);
            fly.setToY(toY - fromY);

            ScaleTransition scale = new ScaleTransition(Duration.millis(650), card);
            scale.setFromX(0.8); scale.setFromY(0.8);
            scale.setToX(1.4);   scale.setToY(1.4);
            scale.setAutoReverse(true);
            scale.setCycleCount(2);

            RotateTransition rotate = new RotateTransition(Duration.millis(650), card);
            rotate.setToAngle(0);

            ParallelTransition anim = new ParallelTransition(fly, scale, rotate);
            anim.play();

            anim.setOnFinished(e -> Platform.runLater(() -> {
                overlay.getChildren().remove(card);
                finishedCount[0]++;

                if (finishedCount[0] == flyingCards.size()) {
                    center.showCards(cardCodes);
                    root.getChildren().remove(overlay);
                }
            }));
        }
    }

    private void createStartOverlay() {
        VBox content = new VBox(40,
                lblWaiting = new Label("Đang chờ chủ phòng bắt đầu ván...") {{
                    setStyle("-fx-font-size: 28px; -fx-text-fill: #FFD700; -fx-font-weight: bold;");
                    setVisible(false);
                }},
                btnStartGame = new Button("Bắt đầu ván") {{
                    setStyle("-fx-font-size: 32px; -fx-padding: 20 60; -fx-background-radius: 50; -fx-background-color: #4CAF50; -fx-text-fill: white;");
                    setOnAction(e -> controller.requestStartGame());
                }}
        );
        content.setAlignment(Pos.CENTER);

        startOverlay = new StackPane(content);
        startOverlay.setStyle("-fx-background-color: rgba(0,0,0,0.92);");
        startOverlay.setVisible(false);

        startOverlay.minWidthProperty().bind(root.widthProperty());
        startOverlay.minHeightProperty().bind(root.heightProperty());

        root.getChildren().add(startOverlay);
    }

    // ⭐ GAME OVER OVERLAY VỚI NÚT THOÁT
    private void createGameOverOverlay() {
        lblWinner = new Label() {{
            setStyle("-fx-font-size: 56px; -fx-font-weight: bold; -fx-text-fill: #FFD700;");
        }};

        lblReadyStatus = new Label("Đang chờ người chơi khác...") {{
            setStyle("-fx-font-size: 28px; -fx-text-fill: #E0E0E0;");
        }};

        // ⭐ NÚT "Chơi tiếp"
        btnPlayAgain = new Button("🎮 Chơi tiếp");
        btnPlayAgain.setStyle("-fx-font-size: 36px; -fx-padding: 20 80; -fx-background-radius: 50; " +
                "-fx-background-color: #4CAF50; -fx-text-fill: white; -fx-cursor: hand;");
        btnPlayAgain.setOnAction(e -> {
            controller.getNetworkClient().send("NEXT_ROUND", null);
            btnPlayAgain.setText("✅ Đã sẵn sàng!");
            btnPlayAgain.setDisable(true);
        });

        // ⭐ NÚT "Thoát phòng"
        btnExitRoom = new Button("🚪 Thoát phòng");
        btnExitRoom.setStyle("-fx-font-size: 36px; -fx-padding: 20 80; -fx-background-radius: 50; " +
                "-fx-background-color: #ef4444; -fx-text-fill: white; -fx-cursor: hand;");
        btnExitRoom.setOnAction(e -> {
            // Gửi thông báo thoát lên server
            controller.getNetworkClient().send("LEAVE_ROOM", new com.google.gson.JsonObject());

            // Về Dashboard
            Platform.runLater(() -> {
                controller.getAppController().showDashboard(
                        controller.getAppController().getCurrentUsername()
                );
            });
        });

        // ⭐ HBox chứa 2 nút
        HBox buttonBox = new HBox(40, btnPlayAgain, btnExitRoom);
        buttonBox.setAlignment(Pos.CENTER);

        VBox content = new VBox(50, lblWinner, buttonBox, lblReadyStatus);
        content.setAlignment(Pos.CENTER);

        gameOverOverlay = new StackPane(content);
        gameOverOverlay.setStyle("-fx-background-color: rgba(0,0,0,0.95);");
        gameOverOverlay.setVisible(false);

        gameOverOverlay.minWidthProperty().bind(root.widthProperty());
        gameOverOverlay.minHeightProperty().bind(root.heightProperty());

        root.getChildren().add(gameOverOverlay);
    }

    private void createQuickPlayOverlay() {
        VBox content = new VBox(50);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(60));
        content.setStyle(
                "-fx-background-color: rgba(0, 0, 0, 0.92); " +
                        "-fx-background-radius: 30; " +
                        "-fx-border-color: #4CAF50; " +
                        "-fx-border-width: 4; " +
                        "-fx-border-radius: 30; " +
                        "-fx-effect: dropshadow(gaussian, rgba(76,175,80,0.9), 40, 0.8, 0, 0);"
        );
        content.setMaxWidth(800);
        content.setMaxHeight(500);

        javafx.scene.shape.Circle loadingCircle = new javafx.scene.shape.Circle(60);
        loadingCircle.setFill(javafx.scene.paint.Color.TRANSPARENT);
        loadingCircle.setStroke(javafx.scene.paint.Color.web("#4CAF50"));
        loadingCircle.setStrokeWidth(8);
        loadingCircle.getStrokeDashArray().addAll(25.0, 15.0);

        RotateTransition rotate = new RotateTransition(Duration.seconds(2), loadingCircle);
        rotate.setByAngle(360);
        rotate.setCycleCount(Animation.INDEFINITE);
        rotate.setInterpolator(javafx.animation.Interpolator.LINEAR);
        rotate.play();

        lblQuickPlayMessage = new Label("🎮 Đang tìm người chơi...");
        lblQuickPlayMessage.setStyle(
                "-fx-font-size: 36px; " +
                        "-fx-font-weight: bold; " +
                        "-fx-text-fill: #FFFFFF; " +
                        "-fx-effect: dropshadow(gaussian, black, 20, 0.8, 0, 0); " +
                        "-fx-wrap-text: true; " +
                        "-fx-text-alignment: center;"
        );
        lblQuickPlayMessage.setMaxWidth(700);

        lblPlayerCount = new Label("1/" + maxPlayers + " người chơi");
        lblPlayerCount.setStyle(
                "-fx-font-size: 28px; " +
                        "-fx-font-weight: bold; " +
                        "-fx-text-fill: #FFD700; " +
                        "-fx-effect: dropshadow(gaussian, black, 10, 0.6, 0, 0);"
        );

        btnQuickPlayStart = new Button("🎯 BẮT ĐẦU CHƠI");
        btnQuickPlayStart.setStyle(
                "-fx-font-size: 42px; " +
                        "-fx-font-weight: bold; " +
                        "-fx-padding: 35 120; " +
                        "-fx-background-color: #4CAF50; " +
                        "-fx-text-fill: white; " +
                        "-fx-background-radius: 60; " +
                        "-fx-cursor: hand; " +
                        "-fx-effect: dropshadow(gaussian, rgba(76,175,80,0.9), 30, 0.9, 0, 0);"
        );
        btnQuickPlayStart.setVisible(false);
        btnQuickPlayStart.setOnAction(e -> {
            controller.requestStartGameQuickPlay();
            btnQuickPlayStart.setDisable(true);
            btnQuickPlayStart.setText("⏳ Đang bắt đầu...");
        });

        ScaleTransition pulse = new ScaleTransition(Duration.seconds(1.3), btnQuickPlayStart);
        pulse.setFromX(1.0);
        pulse.setToX(1.12);
        pulse.setFromY(1.0);
        pulse.setToY(1.12);
        pulse.setCycleCount(Animation.INDEFINITE);
        pulse.setAutoReverse(true);
        pulse.play();

        btnQuickPlayStart.setOnMouseEntered(e -> {
            btnQuickPlayStart.setScaleX(1.08);
            btnQuickPlayStart.setScaleY(1.08);
        });
        btnQuickPlayStart.setOnMouseExited(e -> {
            btnQuickPlayStart.setScaleX(1.0);
            btnQuickPlayStart.setScaleY(1.0);
        });

        content.getChildren().addAll(
                loadingCircle,
                lblQuickPlayMessage,
                lblPlayerCount,
                btnQuickPlayStart
        );

        quickPlayOverlay = new StackPane(content);
        quickPlayOverlay.setStyle("-fx-background-color: rgba(0, 0, 0, 0.75);");
        quickPlayOverlay.setVisible(false);

        quickPlayOverlay.minWidthProperty().bind(root.widthProperty());
        quickPlayOverlay.minHeightProperty().bind(root.heightProperty());

        root.getChildren().add(quickPlayOverlay);

        this.lblPlayerCountInOverlay = lblPlayerCount;
    }

    public void showQuickPlayWaiting(boolean isOwner, int playerCount, int maxPlayers) {
        this.maxPlayers = maxPlayers;

        Platform.runLater(() -> {
            quickPlayOverlay.setVisible(true);

            if (lblPlayerCountInOverlay != null) {
                lblPlayerCountInOverlay.setText(playerCount + "/" + maxPlayers + " người chơi");

                if (playerCount == maxPlayers) {
                    lblPlayerCountInOverlay.setStyle(
                            "-fx-font-size: 36px; " +
                                    "-fx-font-weight: bold; " +
                                    "-fx-text-fill: #00FF00; " +
                                    "-fx-effect: dropshadow(gaussian, #00FF00, 25, 1.0, 0, 0);"
                    );
                } else if (playerCount >= maxPlayers - 1) {
                    lblPlayerCountInOverlay.setStyle(
                            "-fx-font-size: 32px; " +
                                    "-fx-font-weight: bold; " +
                                    "-fx-text-fill: #FFA500; " +
                                    "-fx-effect: dropshadow(gaussian, #FFA500, 20, 0.8, 0, 0);"
                    );
                } else {
                    lblPlayerCountInOverlay.setStyle(
                            "-fx-font-size: 32px; " +
                                    "-fx-font-weight: bold; " +
                                    "-fx-text-fill: #FFD700; " +
                                    "-fx-effect: dropshadow(gaussian, black, 15, 0.8, 0, 0);"
                    );
                }
            }

            if (playerCount < maxPlayers) {
                lblQuickPlayMessage.setText("🎮 Vui lòng chờ người chơi khác vào bàn...");
                lblQuickPlayMessage.setVisible(true);
                btnQuickPlayStart.setVisible(false);
            } else {
                if (isOwner) {
                    lblQuickPlayMessage.setText("✅ Đủ người rồi! Sẵn sàng chưa?");
                    btnQuickPlayStart.setVisible(true);
                    btnQuickPlayStart.setDisable(false);
                    btnQuickPlayStart.setText("🎯 BẮT ĐẦU CHƠI");
                } else {
                    lblQuickPlayMessage.setText("⏳ Đang chờ chủ phòng bắt đầu...");
                    btnQuickPlayStart.setVisible(false);
                }
                lblQuickPlayMessage.setVisible(true);
            }
        });
    }

    public void hideQuickPlayOverlay() {
        Platform.runLater(() -> {
            FadeTransition fade = new FadeTransition(Duration.millis(500), quickPlayOverlay);
            fade.setFromValue(1.0);
            fade.setToValue(0.0);
            fade.setOnFinished(e -> quickPlayOverlay.setVisible(false));
            fade.play();
        });
    }

    public void hideGameOverScreen() {
        gameOverOverlay.setVisible(false);
    }

    public void updateReadyCount(String text) {
        lblReadyStatus.setText(text);
    }

    public void showStartOverlay(boolean isOwner) {
        btnStartGame.setVisible(isOwner);
        lblWaiting.setVisible(!isOwner);
        startOverlay.setVisible(true);
    }

    public void hideStartOverlay() {
        startOverlay.setVisible(false);
    }

    public void showPassMessage(String message) {
        center.showPassMessage(message);
    }

    public CenterPlay getCenter() {
        return center;
    }

    public StackPane getRoot() {
        return root;
    }

    public int getMaxPlayers() {
        return maxPlayers;
    }

    public void showGameOverScreen(String winner, String message) {
        lblWinner.setText(message);
        btnPlayAgain.setText("🎮 Chơi tiếp");
        btnPlayAgain.setDisable(false);
        lblReadyStatus.setText("Đang chờ người chơi khác...");
        gameOverOverlay.setVisible(true);
    }

    // ⭐ HIỆN LẠI GAME OVER VỚI SỐ NGƯỜI MỚI SAU KHI CÓ NGƯỜI THOÁT
    public void showGameOverWithNewCount(int currentCount, int maxCount, boolean isOwner) {
        Platform.runLater(() -> {
            // ⭐ QUAN TRỌNG: Phải tạo lại event handler
            btnPlayAgain.setOnAction(e -> {
                controller.getNetworkClient().send("NEXT_ROUND", null);
                btnPlayAgain.setText("✅ Đã sẵn sàng!");
                btnPlayAgain.setDisable(true);
            });

            btnExitRoom.setOnAction(e -> {
                controller.getNetworkClient().send("LEAVE_ROOM", new com.google.gson.JsonObject());
                Platform.runLater(() -> {
                    controller.getAppController().showDashboard(
                            controller.getAppController().getCurrentUsername()
                    );
                });
            });

            // Reset nút "Chơi tiếp"
            btnPlayAgain.setText("🎮 Chơi tiếp");
            btnPlayAgain.setDisable(false);

            // Reset nút "Thoát phòng"
            btnExitRoom.setText("🚪 Thoát phòng");
            btnExitRoom.setDisable(false);

            // Cập nhật trạng thái
            lblReadyStatus.setText("Đang chờ người chơi khác... (0/" + maxCount + ")");
            lblWinner.setText("🎮 Sẵn sàng chơi tiếp với " + currentCount + " người?");

            // Đảm bảo overlay hiển thị
            gameOverOverlay.setVisible(true);
            gameOverOverlay.toFront();

            System.out.println("🔄 Cập nhật Game Over: " + currentCount + "/" + maxCount + " người");
            System.out.println("🔘 Nút Chơi tiếp: " + !btnPlayAgain.isDisabled());
            System.out.println("🔘 Nút Thoát: " + !btnExitRoom.isDisabled());
        });
    }

    public void updatePlayerPoints(Map<String, Integer> playerPoints) {
        if (playerPoints == null || playerPoints.isEmpty()) {
            System.out.println("⚠️ Không có dữ liệu điểm!");
            return;
        }

        System.out.println("🎯 Bắt đầu cập nhật điểm cho " + maxPlayers + " người chơi...");

        String[] positions = {"p1", "p2", "p3", "p4"};

        for (int serverIdx = 0; serverIdx < maxPlayers; serverIdx++) {
            String posKey = positions[serverIdx];

            if (!playerPoints.containsKey(posKey)) {
                System.out.println("⚠️ Không tìm thấy điểm cho " + posKey);
                continue;
            }

            int points = playerPoints.get(posKey);

            // Tính displayIdx giống như updatePlayerCardCounts
            int displayIdx;
            if (maxPlayers == 2) {
                int relativePos = (serverIdx - myIndex + maxPlayers) % maxPlayers;
                displayIdx = (relativePos == 0) ? 0 : 2;
            } else if (maxPlayers == 3) {
                displayIdx = (serverIdx - myIndex + maxPlayers) % maxPlayers;
            } else {
                // maxPlayers == 4
                displayIdx = (serverIdx - myIndex + 4) % 4;
            }

            // Cập nhật điểm cho PlayerBox
            if (displayIdx >= 0 && displayIdx < players.length) {
                players[displayIdx].updatePoints(points);
                System.out.println("💰 Cập nhật " + posKey + " -> display[" + displayIdx +
                        "]: " + points + " điểm");
            } else {
                System.out.println("⚠️ displayIdx không hợp lệ: " + displayIdx);
            }
        }

        System.out.println("✅ Hoàn thành cập nhật điểm!");
    }

    // ⭐ TẠO KHUNG CHAT
    private void createChatBox() {
        // ============= CHAT DISPLAY (Màn hiển thị tin nhắn) =============
        chatDisplay = new javafx.scene.control.TextArea();
        chatDisplay.setEditable(false);
        chatDisplay.setWrapText(true);
        chatDisplay.setPrefHeight(320);
        chatDisplay.setStyle(
                "-fx-control-inner-background: rgba(20, 30, 48, 0.95); " +
                        "-fx-text-fill: black; " +
                        "-fx-font-size: 14px; " +
                        "-fx-font-family: 'Segoe UI', Arial, sans-serif; " +
                        "-fx-background-color: transparent; " +
                        "-fx-background-radius: 0; " +
                        "-fx-padding: 15; " +
                        "-fx-border-width: 0; " +
                        "-fx-highlight-fill: rgba(59, 130, 246, 0.3); " +
                        "-fx-highlight-text-fill: white;"
        );

        // ============= INPUT FIELD (Ô nhập tin nhắn) =============
        chatInput = new javafx.scene.control.TextField();
        chatInput.setPromptText("💭 Nhập tin nhắn...");
        chatInput.setPrefHeight(50);
        chatInput.setStyle(
                "-fx-background-color: linear-gradient(to right, rgba(30, 41, 59, 0.9), rgba(51, 65, 85, 0.9)); " +
                        "-fx-text-fill: white; " +
                        "-fx-prompt-text-fill: rgba(148, 163, 184, 0.7); " +
                        "-fx-font-size: 15px; " +
                        "-fx-padding: 0 15; " +
                        "-fx-background-radius: 12; " +
                        "-fx-border-color: rgba(59, 130, 246, 0.3); " +
                        "-fx-border-width: 2; " +
                        "-fx-border-radius: 12; " +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.4), 8, 0.3, 0, 2);"
        );

        // Hiệu ứng khi focus vào input
        chatInput.focusedProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal) {
                chatInput.setStyle(
                        "-fx-background-color: linear-gradient(to right, rgba(30, 41, 59, 1), rgba(51, 65, 85, 1)); " +
                                "-fx-text-fill: white; " +
                                "-fx-prompt-text-fill: rgba(148, 163, 184, 0.7); " +
                                "-fx-font-size: 15px; " +
                                "-fx-padding: 0 15; " +
                                "-fx-background-radius: 12; " +
                                "-fx-border-color: rgba(59, 130, 246, 0.8); " +
                                "-fx-border-width: 2; " +
                                "-fx-border-radius: 12; " +
                                "-fx-effect: dropshadow(gaussian, rgba(59, 130, 246, 0.5), 12, 0.6, 0, 0);"
                );
            } else {
                chatInput.setStyle(
                        "-fx-background-color: linear-gradient(to right, rgba(30, 41, 59, 0.9), rgba(51, 65, 85, 0.9)); " +
                                "-fx-text-fill: white; " +
                                "-fx-prompt-text-fill: rgba(148, 163, 184, 0.7); " +
                                "-fx-font-size: 15px; " +
                                "-fx-padding: 0 15; " +
                                "-fx-background-radius: 12; " +
                                "-fx-border-color: rgba(59, 130, 246, 0.3); " +
                                "-fx-border-width: 2; " +
                                "-fx-border-radius: 12; " +
                                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.4), 8, 0.3, 0, 2);"
                );
            }
        });

        // ============= SEND BUTTON (Nút gửi) =============
        Button btnSend = new Button("📤");
        btnSend.setPrefWidth(50);
        btnSend.setPrefHeight(50);
        btnSend.setStyle(
                "-fx-background-color: linear-gradient(to bottom right, #3b82f6, #2563eb); " +
                        "-fx-text-fill: white; " +
                        "-fx-font-size: 20px; " +
                        "-fx-font-weight: bold; " +
                        "-fx-cursor: hand; " +
                        "-fx-background-radius: 12; " +
                        "-fx-border-radius: 12; " +
                        "-fx-effect: dropshadow(gaussian, rgba(59, 130, 246, 0.6), 15, 0.5, 0, 3);"
        );
        btnSend.setOnAction(e -> sendMessage());

        // Hover effect cho nút gửi
        btnSend.setOnMouseEntered(e -> {
            btnSend.setStyle(
                    "-fx-background-color: linear-gradient(to bottom right, #2563eb, #1d4ed8); " +
                            "-fx-text-fill: white; " +
                            "-fx-font-size: 20px; " +
                            "-fx-font-weight: bold; " +
                            "-fx-cursor: hand; " +
                            "-fx-background-radius: 12; " +
                            "-fx-border-radius: 12; " +
                            "-fx-scale-x: 1.05; " +
                            "-fx-scale-y: 1.05; " +
                            "-fx-effect: dropshadow(gaussian, rgba(59, 130, 246, 0.9), 20, 0.7, 0, 5);"
            );
        });

        btnSend.setOnMouseExited(e -> {
            btnSend.setStyle(
                    "-fx-background-color: linear-gradient(to bottom right, #3b82f6, #2563eb); " +
                            "-fx-text-fill: white; " +
                            "-fx-font-size: 20px; " +
                            "-fx-font-weight: bold; " +
                            "-fx-cursor: hand; " +
                            "-fx-background-radius: 12; " +
                            "-fx-border-radius: 12; " +
                            "-fx-effect: dropshadow(gaussian, rgba(59, 130, 246, 0.6), 15, 0.5, 0, 3);"
            );
        });

        btnSend.setOnMousePressed(e -> {
            btnSend.setScaleX(0.95);
            btnSend.setScaleY(0.95);
        });

        btnSend.setOnMouseReleased(e -> {
            btnSend.setScaleX(1.0);
            btnSend.setScaleY(1.0);
        });

        // Enter để gửi
        chatInput.setOnAction(e -> sendMessage());

        // ============= INPUT BOX (Hộp chứa input + button) =============
        HBox inputBox = new HBox(12, chatInput, btnSend);
        inputBox.setAlignment(Pos.CENTER);
        inputBox.setPadding(new Insets(12, 15, 15, 15));
        inputBox.setStyle("-fx-background-color: rgba(15, 23, 42, 0.95);");
        HBox.setHgrow(chatInput, Priority.ALWAYS);

        // ============= TITLE BAR (Thanh tiêu đề) =============
        Label lblTitle = new Label("💬 CHAT");
        lblTitle.setStyle(
                "-fx-font-size: 18px; " +
                        "-fx-font-weight: bold; " +
                        "-fx-text-fill: white; " +
                        "-fx-padding: 12 15; " +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.8), 6, 0.4, 0, 2);"
        );

        // Icon online indicator
        javafx.scene.shape.Circle onlineIndicator = new javafx.scene.shape.Circle(5);
        onlineIndicator.setFill(javafx.scene.paint.Color.web("#10b981"));
        onlineIndicator.setEffect(new javafx.scene.effect.DropShadow(
                javafx.scene.effect.BlurType.GAUSSIAN,
                javafx.scene.paint.Color.web("#10b981", 0.8),
                15, 0.8, 0, 0
        ));

        // Animation cho indicator
        javafx.animation.ScaleTransition pulse = new javafx.animation.ScaleTransition(
                javafx.util.Duration.seconds(1.5), onlineIndicator
        );
        pulse.setFromX(1.0);
        pulse.setFromY(1.0);
        pulse.setToX(1.4);
        pulse.setToY(1.4);
        pulse.setCycleCount(javafx.animation.Animation.INDEFINITE);
        pulse.setAutoReverse(true);
        pulse.play();

        HBox titleLeft = new HBox(10, lblTitle, onlineIndicator);
        titleLeft.setAlignment(Pos.CENTER_LEFT);

        // Nút đóng chat với icon đẹp
        Button btnClose = new Button("✕");
        btnClose.setStyle(
                "-fx-background-color: rgba(239, 68, 68, 0.2); " +
                        "-fx-text-fill: white; " +
                        "-fx-font-size: 18px; " +
                        "-fx-font-weight: bold; " +
                        "-fx-cursor: hand; " +
                        "-fx-padding: 8 12; " +
                        "-fx-background-radius: 8; " +
                        "-fx-border-radius: 8;"
        );
        btnClose.setOnAction(e -> toggleChat());

        btnClose.setOnMouseEntered(e -> {
            btnClose.setStyle(
                    "-fx-background-color: rgba(239, 68, 68, 0.9); " +
                            "-fx-text-fill: white; " +
                            "-fx-font-size: 18px; " +
                            "-fx-font-weight: bold; " +
                            "-fx-cursor: hand; " +
                            "-fx-padding: 8 12; " +
                            "-fx-background-radius: 8; " +
                            "-fx-border-radius: 8; " +
                            "-fx-effect: dropshadow(gaussian, rgba(239, 68, 68, 0.7), 12, 0.6, 0, 0);"
            );
        });

        btnClose.setOnMouseExited(e -> {
            btnClose.setStyle(
                    "-fx-background-color: rgba(239, 68, 68, 0.2); " +
                            "-fx-text-fill: white; " +
                            "-fx-font-size: 18px; " +
                            "-fx-font-weight: bold; " +
                            "-fx-cursor: hand; " +
                            "-fx-padding: 8 12; " +
                            "-fx-background-radius: 8; " +
                            "-fx-border-radius: 8;"
            );
        });

        HBox titleBar = new HBox(titleLeft, btnClose);
        titleBar.setAlignment(Pos.CENTER);
        HBox.setHgrow(titleLeft, Priority.ALWAYS);
        titleBar.setStyle(
                "-fx-background-color: linear-gradient(to right, rgba(30, 41, 59, 0.98), rgba(51, 65, 85, 0.98)); " +
                        "-fx-border-color: transparent transparent rgba(59, 130, 246, 0.5) transparent; " +
                        "-fx-border-width: 0 0 2 0; " +
                        "-fx-padding: 5 10;"
        );

        // ============= CHAT BOX CHÍNH =============
        chatBox = new VBox(0, titleBar, chatDisplay, inputBox);
        chatBox.setMaxWidth(400);
        chatBox.setMaxHeight(500);
        chatBox.setStyle(
                "-fx-background-color: linear-gradient(to bottom, rgba(15, 23, 42, 0.98), rgba(10, 15, 30, 0.98)); " +
                        "-fx-background-radius: 16; " +
                        "-fx-border-color: linear-gradient(to bottom, rgba(59, 130, 246, 0.6), rgba(139, 92, 246, 0.4)); " +
                        "-fx-border-width: 2; " +
                        "-fx-border-radius: 16; " +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.9), 40, 0.7, 0, 10);"
        );
        chatBox.setVisible(false);

        StackPane.setAlignment(chatBox, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(chatBox, new Insets(0, 30, 100, 0));

        root.getChildren().add(chatBox);
    }

    // ⭐ BẬT/TẮT CHAT
    private void toggleChat() {
        isChatVisible = !isChatVisible;
        chatBox.setVisible(isChatVisible);

        if (isChatVisible) {
            chatInput.requestFocus();
            btnChat.setStyle("-fx-font-size: 24px; -fx-background-color: #ef4444; " +
                    "-fx-text-fill: white; -fx-padding: 15; -fx-background-radius: 50%; " +
                    "-fx-cursor: hand; -fx-min-width: 60; -fx-min-height: 60;");

            // ⭐ DI CHUYỂN CHAT BOX GẦN NÚT CHAT
            positionChatBoxNearButton();
        } else {
            btnChat.setStyle("-fx-font-size: 24px; -fx-background-color: #3b82f6; " +
                    "-fx-text-fill: white; -fx-padding: 15; -fx-background-radius: 50%; " +
                    "-fx-cursor: hand; -fx-min-width: 60; -fx-min-height: 60;");
        }
    }

    // ⭐ GỬI TIN NHẮN
    private void sendMessage() {
        String text = chatInput.getText().trim();
        if (text.isEmpty()) return;

        // Gửi lên server
        com.google.gson.JsonObject payload = new com.google.gson.JsonObject();
        payload.addProperty("text", text);
        controller.getNetworkClient().send("CHAT", payload);

        // Xóa input
        chatInput.clear();
        chatInput.requestFocus();
    }

    // ⭐ HIỂN THỊ TIN NHẮN NHẬN ĐƯỢC
    public void addChatMessage(String from, String message) {
        Platform.runLater(() -> {
            // Xóa chatDisplay và dùng ScrollPane + VBox để hiển thị tin nhắn với màu sắc
            // Nếu chưa chuyển sang VBox, tạm thời dùng cách này:

            String currentText = chatDisplay.getText();

            // Tạo tin nhắn với format đẹp
            String timestamp = new java.text.SimpleDateFormat("HH:mm").format(new java.util.Date());
            String newMessage = String.format("╭─ %s • %s\n│ %s\n╰────────────────\n\n",
                    from, timestamp, message);

            chatDisplay.setText(currentText + newMessage);

            // Scroll xuống dưới cùng
            chatDisplay.setScrollTop(Double.MAX_VALUE);

            // Animation khi có tin nhắn mới (nếu chat đang đóng)
            if (!isChatVisible && btnChat != null) {
                // Tạo hiệu ứng notification badge
                javafx.animation.Timeline blink = new javafx.animation.Timeline(
                        new javafx.animation.KeyFrame(javafx.util.Duration.ZERO,
                                new javafx.animation.KeyValue(btnChat.scaleXProperty(), 1.0),
                                new javafx.animation.KeyValue(btnChat.scaleYProperty(), 1.0)),
                        new javafx.animation.KeyFrame(javafx.util.Duration.millis(200),
                                new javafx.animation.KeyValue(btnChat.scaleXProperty(), 1.2),
                                new javafx.animation.KeyValue(btnChat.scaleYProperty(), 1.2)),
                        new javafx.animation.KeyFrame(javafx.util.Duration.millis(400),
                                new javafx.animation.KeyValue(btnChat.scaleXProperty(), 1.0),
                                new javafx.animation.KeyValue(btnChat.scaleYProperty(), 1.0))
                );
                blink.setCycleCount(3);
                blink.play();
            }
        });
    }

    private void makeDraggable(Button button) {
        button.setOnMousePressed(event -> {
            // Lưu vị trí chuột khi bắt đầu kéo (tương đối với button)
            dragOffsetX = event.getSceneX();
            dragOffsetY = event.getSceneY();

            isDragging = false; // Chưa kéo, chỉ mới nhấn

            // Hiệu ứng nhấn
            button.setScaleX(0.95);
            button.setScaleY(0.95);

            event.consume();
        });

        button.setOnMouseDragged(event -> {
            isDragging = true; // Đang kéo

            // Đổi con trỏ chuột
            button.setCursor(javafx.scene.Cursor.MOVE);

            // Tính khoảng cách di chuyển
            double deltaX = event.getSceneX() - dragOffsetX;
            double deltaY = event.getSceneY() - dragOffsetY;

            // Cập nhật vị trí mới bằng translate
            double newTranslateX = button.getTranslateX() + deltaX;
            double newTranslateY = button.getTranslateY() + deltaY;

            // Lấy vị trí thực tế của button trên scene
            Bounds boundsInScene = button.localToScene(button.getBoundsInLocal());
            double buttonWidth = button.getWidth();
            double buttonHeight = button.getHeight();

            // Giới hạn trong màn hình
            double minX = -boundsInScene.getMinX();
            double maxX = root.getWidth() - boundsInScene.getMinX() - buttonWidth;
            double minY = -boundsInScene.getMinY();
            double maxY = root.getHeight() - boundsInScene.getMinY() - buttonHeight;

            newTranslateX = Math.max(minX, Math.min(newTranslateX, maxX));
            newTranslateY = Math.max(minY, Math.min(newTranslateY, maxY));

            button.setTranslateX(newTranslateX);
            button.setTranslateY(newTranslateY);

            // Cập nhật vị trí chuột cho lần kéo tiếp theo
            dragOffsetX = event.getSceneX();
            dragOffsetY = event.getSceneY();

            event.consume();
        });

        button.setOnMouseReleased(event -> {
            // Trả lại con trỏ chuột
            button.setCursor(javafx.scene.Cursor.HAND);

            // Trả về kích thước bình thường
            button.setScaleX(1.0);
            button.setScaleY(1.0);

            // Nếu chỉ click (không kéo), thì mở chat
            if (!isDragging) {
                toggleChat();
            } else {
                // Hiệu ứng nhẹ khi thả sau khi kéo
                javafx.animation.ScaleTransition bounce =
                        new javafx.animation.ScaleTransition(javafx.util.Duration.millis(150), button);
                bounce.setFromX(1.0);
                bounce.setFromY(1.0);
                bounce.setToX(1.05);
                bounce.setToY(1.05);
                bounce.setCycleCount(2);
                bounce.setAutoReverse(true);
                bounce.play();
            }

            isDragging = false;
            event.consume();
        });

        button.setOnMouseEntered(event -> {
            button.setCursor(javafx.scene.Cursor.HAND);
        });
    }

    private void positionChatBoxNearButton() {
        // Lấy vị trí thực tế của nút chat trên scene
        Bounds btnBounds = btnChat.localToScene(btnChat.getBoundsInLocal());

        double btnCenterX = btnBounds.getMinX() + btnBounds.getWidth() / 2;
        double btnCenterY = btnBounds.getMinY() + btnBounds.getHeight() / 2;

        double chatWidth = 350;
        double chatHeight = 450;

        // Xác định vị trí tốt nhất cho chat box
        double chatX, chatY;

        // Ưu tiên đặt bên trái nút
        chatX = btnBounds.getMinX() - chatWidth - 20;
        chatY = btnBounds.getMinY() - chatHeight + 60;

        // Nếu chat box ra ngoài bên trái, đặt bên phải nút
        if (chatX < 10) {
            chatX = btnBounds.getMaxX() + 20;
        }

        // Nếu chat box vẫn ra ngoài bên phải, đặt sát biên phải
        if (chatX + chatWidth > root.getWidth() - 10) {
            chatX = root.getWidth() - chatWidth - 10;
        }

        // Giới hạn theo chiều dọc
        if (chatY < 10) {
            chatY = 10;
        }
        if (chatY + chatHeight > root.getHeight() - 10) {
            chatY = root.getHeight() - chatHeight - 10;
        }

        // Cập nhật vị trí chat box
        chatBox.setTranslateX(0);
        chatBox.setTranslateY(0);
        chatBox.setLayoutX(chatX);
        chatBox.setLayoutY(chatY);

        // Xóa alignment và margin để đặt vị trí tự do
        StackPane.setAlignment(chatBox, null);
        StackPane.setMargin(chatBox, null);
    }
}

