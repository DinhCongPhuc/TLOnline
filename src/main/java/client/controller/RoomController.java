package main.java.client.controller;

import com.google.gson.*;
import javafx.application.Platform;
import main.java.client.network.NetworkClient;
import main.java.client.view.RoomView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class RoomController {
    private final NetworkClient client;
    private final AppController app;
    private RoomView view;
    private boolean isReady = false;
    private boolean isQuickPlay = false;

    public RoomController(NetworkClient client, AppController app) {
        this.client = client;
        this.app = app;

        // Đăng ký handler riêng (không cần addHandler nếu dùng handleMessage)
        // Nhưng để chắc chắn, vẫn giữ
        client.addHandler("ERROR", this::handleError);
        client.addHandler("ROOM_UPDATE", this::handleRoomUpdate);
        client.addHandler("ROOM_CREATED", this::handleRoomCreated);
        client.addHandler("GAME_START", this::handleGameStart); // QUAN TRỌNG!
    }

    // Payload classes
    static class CreateRoomPayload {
        String roomName;
        int maxPlayers;

        CreateRoomPayload(String n, int max) {
            this.roomName = n;
            this.maxPlayers = max;
        }
    }

    static class JoinRoomPayload {
        String roomId;
        JoinRoomPayload(String id) { this.roomId = id; }
    }

    public void setView(RoomView view) {
        this.view = view;
    }

    public void createRoom(String name, int maxPlayers) {
        client.send("CREATE_ROOM", new CreateRoomPayload(name, maxPlayers));
    }

    public void joinRoom(String roomId) {
        client.send("JOIN_ROOM", new JoinRoomPayload(roomId));
    }

    public void ready() {
        if (isReady) return;
        isReady = true;
        client.send("READY", new JsonObject()); // Gửi object rỗng
        System.out.println("ĐÃ GỬI READY!");
    }

    // SỬA: Chỉ nhận 1 tham số
    private void handleRoomUpdate(JsonObject msg) {
        JsonObject payload = msg.getAsJsonObject("payload");

        // PHÒNG CHỐNG 2 ĐỊNH DẠNG KHÁC NHAU
        JsonArray playersArr;
        if (payload.has("players") && payload.get("players").isJsonArray()) {
            playersArr = payload.getAsJsonArray("players");
        } else {
            // Nếu không có → tạo rỗng
            playersArr = new JsonArray();
        }

        List<Map<String, Object>> players = new ArrayList<>();

        for (JsonElement e : playersArr) {
            if (e.isJsonObject()) {
                // Định dạng mới: {name: "...", ready: true}
                JsonObject o = e.getAsJsonObject();
                players.add(Map.of(
                        "name", o.get("name").getAsString(),
                        "ready", o.has("ready") ? o.get("ready").getAsBoolean() : false
                ));
            } else if (e.isJsonPrimitive()) {
                // Định dạng cũ: "phucdc"
                String name = e.getAsString();
                players.add(Map.of("name", name, "ready", false));
            }
        }

        String roomId = payload.has("roomId") ? payload.get("roomId").getAsString() : "unknown";

        if (view != null) {
            Platform.runLater(() -> view.updateRoomPlayers(players, roomId));
        }
    }

    private void handleRoomCreated(JsonObject msg) {
        String roomId = msg.getAsJsonObject("payload").get("roomId").getAsString();
        System.out.println("Tạo phòng thành công: " + roomId);
        if (view != null) {
            Platform.runLater(() -> view.setRoomId(roomId));
        }
    }

    private void handleError(JsonObject msg) {
        String error = msg.getAsJsonObject("payload").get("message").getAsString();
        if (view != null) {
            Platform.runLater(() -> view.showError(error));
        }
    }

    // QUAN TRỌNG: Gọi đúng method có payload
    private void handleGameStart(JsonObject msg) {
        System.out.println("NHẬN GAME_START → CHUYỂN SANG MÀN HÌNH CHƠI!");
        Platform.runLater(() -> app.showGameWithPayload(msg)); // ĐÚNG!
    }

    // Giữ lại để AppController forward (dự phòng)
    public void handleMessage(JsonObject msg) {
        String type = msg.get("type").getAsString();
        switch (type) {
            case "ROOM_UPDATE" -> handleRoomUpdate(msg);
            case "ROOM_CREATED" -> handleRoomCreated(msg);
            case "ERROR" -> handleError(msg);
            case "GAME_START" -> handleGameStart(msg);
        }
    }
}