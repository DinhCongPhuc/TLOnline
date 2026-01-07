package main.java.client.controller;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;
import main.java.client.network.NetworkClient;
import main.java.client.view.*;

public class AppController {
    private Stage stage;
    private NetworkClient client;
    private Gson gson = new Gson();
    private RoomController roomController;  // ← THÊM DÒNG NÀY
    private GameController gameController;

    public AppController(Stage stage, NetworkClient client) {
        this.stage = stage;
        this.client = client;

        // Lắng nghe message chung
        client.setOnMessage(this::handleMessage);
    }

    public void showLogin() {
        LoginView view = new LoginView(this);
        Scene scene = new Scene(view.getRoot(), 1550, 830);
        stage.setScene(scene);
        stage.setTitle("Đăng nhập - Tiến Lên Online");
        stage.centerOnScreen();
        stage.show();
    }

    public void showRoom() {
        Platform.runLater(() -> {
            RoomController rc = new RoomController(client, this);
            RoomView rv = new RoomView(rc, this);
            rc.setView(rv);
            this.roomController = rc;

            Scene scene = new Scene(rv.getRoot(), 1550, 830);
            stage.setScene(scene);
            stage.setTitle("Phòng Chơi");
            stage.setMaximized(true);
            stage.show();
        });
    }

    public void showGameWithPayload(JsonObject gameStartMsg) {
        Platform.runLater(() -> {
            GameController gc = new GameController(client, this, gameStartMsg.getAsJsonObject("payload"));
            GameView gameView = new GameView(gc);
            gc.setView(gameView);
            this.gameController = gc;

            // Tạo Scene với root
            Scene scene = new Scene(gameView.getRoot());
            scene.getStylesheets().add(getClass().getResource("/styles/game.css").toExternalForm());

            // QUAN TRỌNG NHẤT: Đợi 1 tick để Stage có kích thước thật → overlay bind đúng
            Platform.runLater(() -> {
                stage.setScene(scene);
                stage.setTitle("Tiến Lên Miền Nam - Đang chơi");
                stage.setMaximized(true);

                // BẮT BUỘC: Force layout để StackPane có kích thước → overlay full màn hình
                gameView.getRoot().requestLayout();

                // Bây giờ mới xử lý game start (sau khi UI đã sẵn sàng)
                gc.handleMessage(gameStartMsg);
            });
        });
    }




    // Chuyển tiếp các message từ main.java.server đến controller phù hợp
    // ============ SỬA LẠI METHOD handleMessage() TRONG AppController.java ============

    private void handleMessage(JsonObject msg) {
        String type = msg.get("type").getAsString();

        switch (type) {
            // === AUTH ===
            case "REGISTER_OK", "REGISTER_FAIL", "LOGIN_OK", "LOGIN_FAIL" -> handleAuthMessage(type, msg);

            // ⭐ QUICK_PLAY_SUCCESS - VÀO THẲNG MÀN HÌNH GAME
            case "QUICK_PLAY_SUCCESS" -> {
                JsonObject payload = msg.getAsJsonObject("payload");

                Platform.runLater(() -> {
                    // TẠO GAME VIEW NGAY LẬP TỨC
                    if (gameController == null) {
                        GameController gc = new GameController(client, this, null);
                        GameView gameView = new GameView(gc);
                        gc.setView(gameView);
                        this.gameController = gc;

                        javafx.scene.Scene scene = new javafx.scene.Scene(gameView.getRoot());
                        scene.getStylesheets().add(getClass().getResource("/styles/game.css").toExternalForm());

                        stage.setScene(scene);
                        stage.setTitle("Tiến Lên Miền Nam - Quick Play");
                        stage.setMaximized(true);
                        gameView.getRoot().requestLayout();
                    }

                    // ⭐ GỌI ĐÚNG METHOD handleQuickPlaySuccess()
                    gameController.handleQuickPlaySuccess(payload);
                    System.out.println("✅ Vào bàn chơi - Chờ người chơi khác...");
                });
            }

            // ⭐ ROOM_UPDATE - CẬP NHẬT SỐ NGƯỜI TRONG OVERLAY
            case "ROOM_UPDATE" -> {
                if (gameController != null) {
                    JsonObject payload = msg.getAsJsonObject("payload");
                    // CHỈ GỌI handleRoomUpdate NẾU CÓ playerCount
                    if (payload.has("playerCount")) {
                        gameController.handleRoomUpdate(payload);
                    }
                } else if (roomController != null) {
                    roomController.handleMessage(msg);
                }
            }

            // ⭐ ROOM_READY - ĐỦ 4 NGƯỜI, HIỆN NÚT START
            case "ROOM_READY" -> {
                if (gameController != null) {
                    gameController.handleRoomReady();
                }
            }

            case "ROOM_CREATED", "ERROR" -> {
                if (roomController != null) {
                    roomController.handleMessage(msg);
                }
            }

            // === GAME - CHUYỂN HẾT CHO GameController ===
            case "GAME_START", "GAME_STATE", "PLAY_RESULT", "GAME_END",
                 "NEW_ROUND", "GAME_OVER", "NEXT_ROUND_READY", "NEW_ROUND_STARTED",
                 "REVEAL_ALL_HANDS"-> {
                if (gameController != null) {
                    gameController.handleMessage(msg);
                } else if ("GAME_START".equals(type)) {
                    Platform.runLater(() -> showGameWithPayload(msg));
                }
            }

            case "PLAYER_LEFT", "FORCE_EXIT_ROOM", "CHAT_BROADCAST" -> {
                if (gameController != null) {
                    gameController.handleMessage(msg);
                }
            }



            case "ROOM_LIST" -> {
                System.out.println("📋 Nhận danh sách phòng");
            }

            default -> System.out.println("⚠️ Unknown message: " + type);
        }
    }

    private String currentUsername = "";

    private void handleAuthMessage(String type, JsonObject msg) {
        JsonObject payload = msg.getAsJsonObject("payload");
        Platform.runLater(() -> {
            switch (type) {
                case "REGISTER_OK" -> {
                    showAlert("Đăng ký thành công!");
                    showLoginView();
                }
                case "REGISTER_FAIL", "LOGIN_FAIL" -> showAlert(payload.get("message").getAsString());
                case "LOGIN_OK" -> {
                    showAlert("Đăng nhập thành công!");
                    String username = payload.get("user").getAsString();
                    showDashboard(username);
                }
            }
        });
    }


    private void showAlert(String text) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setHeaderText(null);
        alert.setContentText(text);
        alert.showAndWait();
    }


    public NetworkClient getClient() {
        return client;
    }

    // Trong AppController
    public void showLoginView() {
        LoginView view = new LoginView(this);
        Scene scene = new Scene(view.getRoot(),1550, 830);
        stage.setScene(scene);
        stage.setTitle("Đăng nhập - Tiến Lên Online");
        stage.setMaximized(true);
        stage.centerOnScreen();
        stage.show();
    }


    public void showRegisterView() {
        RegisterView view = new RegisterView(this);
        Scene scene = new Scene(view.getRoot(), 1550, 830);
        stage.setScene(scene);
        stage.setTitle("Đăng ký - Tiến Lên Online");
        stage.centerOnScreen();
        stage.show();
    }

    public void showDashboard(String username) {
        DashboardView dashboard = new DashboardView(this, username);

        Platform.runLater(() -> {
            Scene scene = new Scene(dashboard);
            stage.setScene(scene);
            stage.setTitle("Trang Chủ — " + username);
            stage.setMaximized(true);
            stage.show();
        });
    }



    public void showLeaderboard() {
        LeaderboardView view = new LeaderboardView(this);

        Platform.runLater(() -> {
            Scene scene = new Scene(view, 1550, 830);
            stage.setScene(scene);
            stage.setTitle("Bảng Xếp Hạng");
            stage.show();
        });
    }

    private JsonObject createRoomUpdateMessage(JsonObject payload) {
        JsonObject msg = new JsonObject();
        msg.addProperty("type", "ROOM_UPDATE");
        msg.add("payload", payload);
        return msg;
    }



    // THÊM METHOD: Gửi request Quick Play
    public void requestQuickPlay() {
        client.send("QUICK_PLAY", new JsonObject());
    }
    public String getCurrentUsername() {
        return currentUsername;
    }

}