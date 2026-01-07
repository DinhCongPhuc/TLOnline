package main.java.client.controller;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import javafx.scene.control.Alert;
import main.java.client.network.NetworkClient;
import main.java.client.view.GameView;
import javafx.application.Platform;
import main.java.server.model.Card;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GameController {
    private final NetworkClient client;
    private final AppController app;
    private GameView view;
    private final Gson gson = new Gson();

    // GAME STATE - BIẾN QUAN TRỌNG NHẤT
    private String myPosition = "p1";                    // "p1", "p2", "p3", "p4"
    private String currentPlayerId = null;               // Người đang đến lượt (từ server)
    private final List<String> playerNames = new ArrayList<>();
    private final List<String> myHand = new ArrayList<>(); // Bài trên tay mình
    private final List<String> selectedCards = new ArrayList<>();
    private final List<String> displayOrder = new ArrayList<>();

    private boolean isRoomOwner = false;
    private String ownerName = "";
    private String currentRoomId = null;
    private int maxPlayers = 4;
    private final Map<String, Integer> playerPoints = new HashMap<>();
//    private boolean hasGameStarted = false; // THÊM DÒNG NÀY

    public GameController(NetworkClient client, AppController app, JsonObject payload) {
        this.client = client;
        this.app = app;

        if (payload != null) {
            initializeFromPayload(payload);
        }
    }

    private void initializeFromPayload(JsonObject payload) {
        if (payload.has("position")) myPosition = payload.get("position").getAsString();
        if (payload.has("playerNames")) {
            JsonArray arr = payload.getAsJsonArray("playerNames");
            playerNames.clear();
            for (int i = 0; i < arr.size(); i++) playerNames.add(arr.get(i).getAsString());
        }
    }

    public void handleMessage(JsonObject msg) {
        String type = msg.get("type").getAsString();
        System.out.println("GameController [GAME] Nhận: " + type);

        switch (type) {
            case "GAME_START" -> {
                // ẨN OVERLAY KHI GAME BẮT ĐẦU
                if (view != null) {
                    view.hideQuickPlayOverlay();
                }
                onGameStart(msg.getAsJsonObject("payload"));
            }
            case "GAME_STATE" -> onGameState(msg.getAsJsonObject("payload"));
            case "PLAY_RESULT" -> onPlayResult(msg.getAsJsonObject("payload"));
            case "GAME_END" -> onGameEnd(msg.getAsJsonObject("payload"));
            case "NEW_ROUND" -> onNewRound(msg.getAsJsonObject("payload"));
            case "GAME_OVER" -> onGameOver(msg.getAsJsonObject("payload"));
            case "NEXT_ROUND_READY" -> onNextRoundReady(msg.getAsJsonObject("payload"));
            case "NEW_ROUND_STARTED" -> onNewRoundStarted();
            case "REVEAL_ALL_HANDS" -> onRevealAllHands(msg.getAsJsonObject("payload"));
            case "PLAYER_LEFT" -> onPlayerLeft(msg.getAsJsonObject("payload"));
            case "FORCE_EXIT_ROOM" -> onForceExitRoom(msg.getAsJsonObject("payload"));
            case "CHAT_BROADCAST" -> onChatReceived(msg.getAsJsonObject("payload"));
            default -> System.out.println("Unknown game message: " + type);
        }
    }

    private void onRoomReady(JsonObject payload) {
        ownerName = payload.get("ownerName").getAsString();
        isRoomOwner = playerNames.get(0).equals(ownerName); // hoặc so sánh chính xác hơn

        Platform.runLater(() -> {
            view.showStartOverlay(isRoomOwner);
        });
    }

    // Gọi khi bấm nút
    public void requestStartGame() {
        if (!isRoomOwner) {
            view.showMessage("Chỉ chủ phòng mới được bắt đầu!");
            return;
        }
        client.send("START_GAME", new JsonObject());
        view.hideStartOverlay();
    }

    private void onGameStart(JsonObject payload) {
        System.out.println("GAME_START: Bắt đầu ván mới!");

        myHand.clear();
        displayOrder.clear();
        selectedCards.clear();
        playerNames.clear();
        playerPoints.clear(); // ⭐ XÓA ĐIỂM CŨ

        // Nhận bài của mình
        JsonArray cardsArr = payload.getAsJsonArray("yourCards");
        for (int i = 0; i < cardsArr.size(); i++) {
            myHand.add(cardsArr.get(i).getAsString());
        }
        displayOrder.addAll(myHand);
        sortDisplayOrder();

        System.out.println("🎴 Tôi nhận được " + myHand.size() + " lá bài: " + myHand);

        // Danh sách người chơi
        JsonArray namesArr = payload.getAsJsonArray("playerNames");
        for (int i = 0; i < namesArr.size(); i++) {
            playerNames.add(namesArr.get(i).getAsString());
        }

        // ⭐ NHẬN ĐIỂM TỪ SERVER
        if (payload.has("playerPoints")) {
            JsonObject points = payload.getAsJsonObject("playerPoints");
            for (String key : points.keySet()) {
                int pointValue = points.get(key).getAsInt();
                playerPoints.put(key, pointValue);
                System.out.println("💰 Điểm " + key + ": " + pointValue);
            }
        } else {
            System.out.println("⚠️ Không nhận được điểm từ server!");
        }

        myPosition = payload.get("position").getAsString();
        currentPlayerId = payload.get("firstPlayerId").getAsString();

        int playersCount = payload.has("playersCount") ?
                payload.get("playersCount").getAsInt() :
                playerNames.size();

        Platform.runLater(() -> {
            view.setPlayersAndMyPosition(playerNames, myPosition);
            view.highlightCurrentPlayer(currentPlayerId);
            view.setHand(displayOrder);

            JsonObject initialHandSizes = new JsonObject();
            if (payload.has("handSizes")) {
                initialHandSizes = payload.getAsJsonObject("handSizes");
            } else {
                for (int i = 1; i <= playersCount; i++) {
                    initialHandSizes.addProperty("p" + i, myHand.size());
                }
            }
            view.updatePlayerCardCounts(initialHandSizes);

            // ⭐ CẬP NHẬT ĐIỂM CHO VIEW
            if (!playerPoints.isEmpty()) {
                view.updatePlayerPoints(playerPoints);
                System.out.println("✅ Đã cập nhật điểm cho UI!");
            } else {
                System.out.println("⚠️ Không có điểm để cập nhật!");
            }

            view.hideGameOverScreen();
            System.out.println("✅ UI đã sẵn sàng - " + myHand.size() + " lá trên tay");
        });
    }

    private void onGameState(JsonObject payload) {
        currentPlayerId = payload.get("currentPlayerId").getAsString();

        String actionType = payload.has("actionType") ? payload.get("actionType").getAsString() : "play";
        String lastActionPlayerId = payload.has("lastActionPlayerId")
                ? payload.get("lastActionPlayerId").getAsString()
                : currentPlayerId;
        // Last play
        List<String> lastPlay = new ArrayList<>();
        if (payload.has("lastPlay") && !payload.get("lastPlay").isJsonNull()) {
            JsonArray arr = payload.getAsJsonArray("lastPlay");
            for (int i = 0; i < arr.size(); i++) {
                lastPlay.add(arr.get(i).getAsString());
            }
        }

        JsonObject handSizes = payload.getAsJsonObject("handSizes");

        Platform.runLater(() -> {
            view.updatePlayerCardCounts(handSizes);
            view.highlightCurrentPlayer(currentPlayerId);

            // Enable/disable nút theo lượt
            boolean isMyTurn = currentPlayerId != null && currentPlayerId.equals(myPosition);
            view.updateButtons(isMyTurn);

            // Nếu là lượt mình → highlight tay bài
            view.getHandPane().highlightMyTurn(isMyTurn);
            if ("play".equals(actionType) && !lastPlay.isEmpty()) {
                // BAY TỪ NGƯỜI VỪA ĐÁNH (lastActionPlayerId)
                view.playCardsWithAnimation(lastPlay, lastActionPlayerId);
            }
            else if ("pass".equals(actionType)) {
                // HIỆN THÔNG BÁO BỎ LƯỢT Ở GIỮA BÀN
                String playerName = getPlayerNameByPosition(lastActionPlayerId);
                view.showPassMessage(playerName + " bỏ lượt!");
            }

            // Luôn cập nhật bài giữa bàn (nếu có)
            view.showLastPlay(lastPlay);
            if (handSizes.has(myPosition)) {
                int myCount = handSizes.get(myPosition).getAsInt();
                if (myCount == 0) {
                    view.getHandPane().clearSelection(); // xóa hết bài của mình nếu hết
                }
            }
        });
    }

    private void onPlayResult(JsonObject payload) {
        boolean success = payload.get("success").getAsBoolean();
        String message = payload.get("message").getAsString();

        Platform.runLater(() -> {
            view.showMessage(success ? "Đánh thành công!" : "Không hợp lệ: " + message);

            if (success) {
                // Xóa bài đã đánh khỏi tay
                myHand.removeAll(selectedCards);
                displayOrder.removeAll(selectedCards);
                view.removePlayedCards(selectedCards);
//                view.setHand(displayOrder); // refresh lại tay bài
                selectedCards.clear();
                view.clearSelection();
            }
        });
    }

    private void onGameEnd(JsonObject payload) {
        String winner = payload.get("winner").getAsString();
        String message = payload.get("message").getAsString();

        Platform.runLater(() -> view.showGameEnd(winner, message));
    }

    private void onNewRound(JsonObject payload) {
        String message = payload.get("message").getAsString();

        selectedCards.clear();

        Platform.runLater(() -> {
            view.showNewRound(message);
            view.getCenter().clear();
            view.showLastPlay(new ArrayList<>());
            view.clearSelection();
            view.updateButtons(false);
        });

        System.out.println("Sẵn sàng cho ván mới...");
    }


    /* ====================== GỬI LÊN SERVER ====================== */

    public void playCards(List<String> cards) {
        if (cards == null || cards.isEmpty()) {
            view.showMessage("Chưa chọn bài!");
            return;
        }

        if (!currentPlayerId.equals(myPosition)) {
            view.showMessage("Chưa đến lượt bạn!");
            return;
        }

        selectedCards.clear();
        selectedCards.addAll(cards);

        JsonObject payload = new JsonObject();
        payload.add("cards", gson.toJsonTree(cards));

        System.out.println("Đánh " + cards.size() + " lá: " + cards);
        client.send("PLAY", payload); // Server đang nhận "PLAY" → OK
    }

    public void pass() {
        if (!currentPlayerId.equals(myPosition)) {
            view.showMessage("Chưa đến lượt bạn!");
            return;
        }
        client.send("PASS", new JsonObject());
        view.showMessage("Đã bỏ lượt");
    }

    public void clearSelection() {
        selectedCards.clear();
        Platform.runLater(() -> view.clearSelection());
    }

    /* ====================== SET VIEW ====================== */

    public void setView(GameView view) {
        this.view = view;

        Platform.runLater(() -> {
            if (!displayOrder.isEmpty()) {
                view.setHand(displayOrder);  // Chỉ cập nhật tay bài
            }
            // KHÔNG GỌI setPlayersAndMyPosition ở đây nữa!
        });
    }

    private String getPlayerNameByPosition(String position) {
        int idx = Integer.parseInt(position.substring(1)) - 1; // "p1" → 0
        if (idx >= 0 && idx < playerNames.size()) {
            return playerNames.get(idx);
        }
        return "Người chơi";
    }

    // Hàm này gọi khi bấm nút "Sắp bài"
//    public void sortHand() {
//        displayOrder.clear();
//        displayOrder.addAll(myHand); // copy hiện tại
//        sortDisplayOrder();         // sắp theo chất + rank
//        view.setHand(displayOrder); // cập nhật giao diện
//    }

    // Hàm sắp bài đẹp (giống ZingPlay: Bích → Chuồn → Rô → Cơ, 3→2)
    private void sortDisplayOrder() {
        displayOrder.sort((a, b) -> {
            Card ca = new Card(a);
            Card cb = new Card(b);

            // 1. So sánh theo rank trước: 3 nhỏ nhất, 2 lớn nhất
            int rankA = ca.getRank().ordinal(); // 3=0, ..., A=11, 2=12
            int rankB = cb.getRank().ordinal();

            // Đặc biệt: 2 là lớn nhất → nếu một lá là 2, lá kia không phải → 2 thắng
            if (ca.getRank() == Card.Rank.TWO && cb.getRank() != Card.Rank.TWO) return 1;
            if (cb.getRank() == Card.Rank.TWO && ca.getRank() != Card.Rank.TWO) return -1;

            if (rankA != rankB) {
                return Integer.compare(rankA, rankB); // 3 nhỏ hơn 4, ..., A nhỏ hơn 2
            }

            // 2. Cùng rank → so theo chất: S → C → D → H
            return Integer.compare(ca.getSuit().ordinal(), cb.getSuit().ordinal());
        });
    }
    // Thêm các hàm mới
    private void onGameOver(JsonObject payload) {
        String winner = payload.get("winner").getAsString();
        String message = payload.get("message").getAsString();
        System.out.println("Nhận GAME_OVER: Winner = " + winner + ", Message = " + message);  // THÊM DÒNG NÀY ĐỂ DEBUG

        Platform.runLater(() -> {
            view.showGameOverScreen(winner, message);  // Hiện overlay + nút "Chơi tiếp"
        });
    }

    private void onNextRoundReady(JsonObject payload) {
        String playerName = payload.get("playerName").getAsString();
        int count = payload.get("readyCount").getAsInt();

        // ⭐ CẬP NHẬT maxPlayers NẾU SERVER GỬI
        if (payload.has("maxPlayers")) {
            this.maxPlayers = payload.get("maxPlayers").getAsInt();
        }

        Platform.runLater(() -> {
            // ⭐ HIỂN THỊ ĐÚNG SỐ NGƯỜI THEO maxPlayers HIỆN TẠI
            view.updateReadyCount(playerName + " đã sẵn sàng! (" + count + "/" + maxPlayers + ")");

            System.out.println("✅ " + playerName + " ready: " + count + "/" + maxPlayers);
        });
    }

    private void onNewRoundStarted() {
        Platform.runLater(() -> {
            view.hideGameOverScreen();  // Ẩn overlay
            view.showTempMessage("Ván mới bắt đầu!", "#4CAF50");
        });
    }

    private void onRevealAllHands(JsonObject payload) {
        JsonObject hands = payload.getAsJsonObject("hands");
        String winnerPosition = payload.get("winnerPosition").getAsString();

        // Lấy bài thắng (bài cuối cùng người thắng đã đánh)
        List<String> winningCards = new ArrayList<>();
        if (payload.has("winningCards")) {
            JsonArray arr = payload.getAsJsonArray("winningCards");
            for (int j = 0; j < arr.size(); j++) {
                winningCards.add(arr.get(j).getAsString());
            }
        }

        // Lấy bài của từng người (trừ người thắng)
        List<List<String>> otherHands = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            String pos = "p" + (i + 1);
            if (hands.has(pos)) {
                JsonArray arr = hands.getAsJsonArray(pos);
                List<String> hand = new ArrayList<>();
                for (int j = 0; j < arr.size(); j++) {
                    hand.add(arr.get(j).getAsString());
                }
                otherHands.add(hand);
            } else {
                otherHands.add(new ArrayList<>()); // Người thắng = rỗng
            }
        }

        int myIndex = switch (myPosition) {
            case "p1" -> 0;
            case "p2" -> 1;
            case "p3" -> 2;
            case "p4" -> 3;
            default -> 0;
        };

        int winnerIndex = Integer.parseInt(winnerPosition.substring(1)) - 1;

        Platform.runLater(() -> {
            // Hiển thị bài còn lại của 3 người khác + thông báo người thắng
            view.getCenter().revealAllHands(otherHands, myIndex, winnerIndex, winningCards);
        });
    }

    public void handleQuickPlaySuccess(JsonObject payload) {
        currentRoomId = payload.get("roomId").getAsString();
        isRoomOwner = payload.get("isOwner").getAsBoolean();
        int playerCount = payload.get("playerCount").getAsInt();

        // ⭐ LẤY maxPlayers TỪ PAYLOAD
        if (payload.has("maxPlayers")) {
            maxPlayers = payload.get("maxPlayers").getAsInt();
        } else {
            maxPlayers = 4; // Mặc định
        }

        System.out.println("🎮 Quick Play: roomId=" + currentRoomId +
                ", isOwner=" + isRoomOwner +
                ", players=" + playerCount + "/" + maxPlayers);

        // CẬP NHẬT VIEW VỚI maxPlayers
        if (view != null) {
            int finalMaxPlayers = maxPlayers;
            Platform.runLater(() -> {
                view.showQuickPlayWaiting(isRoomOwner, playerCount, finalMaxPlayers);
            });
        }
    }

    // ⭐ METHOD 2: XỬ LÝ ROOM UPDATE - NHẬN maxPlayers
    public void handleRoomUpdate(JsonObject payload) {
        // CHỈ XỬ LÝ KHI CÓ playerCount
        if (!payload.has("playerCount")) {
            System.out.println("⏭️  Bỏ qua ROOM_UPDATE không có playerCount");
            return;
        }

        int playerCount = payload.get("playerCount").getAsInt();

        // ⭐ CẬP NHẬT maxPlayers NẾU CÓ
        if (payload.has("maxPlayers")) {
            maxPlayers = payload.get("maxPlayers").getAsInt();
        }

        System.out.println("🔄 Room Update: " + playerCount + "/" + maxPlayers + " người");

        if (view != null) {
            int finalMaxPlayers = maxPlayers;
            Platform.runLater(() -> {
                view.showQuickPlayWaiting(isRoomOwner, playerCount, finalMaxPlayers);
            });
        }
    }

    // ⭐ METHOD 3: XỬ LÝ ROOM READY - DÙNG maxPlayers ĐÃ LƯU
    public void handleRoomReady() {
        System.out.println("✅ Đủ " + maxPlayers + " người - Chủ phòng: " + isRoomOwner);

        if (view != null) {
            int finalMaxPlayers = maxPlayers;
            Platform.runLater(() -> {
                view.showQuickPlayWaiting(isRoomOwner, maxPlayers, finalMaxPlayers);
            });
        }
    }

    private void onPlayerLeft(JsonObject payload) {
        String message = payload.get("message").getAsString();
        int newPlayerCount = payload.get("playerCount").getAsInt();
        int newMaxPlayers = payload.get("maxPlayers").getAsInt();
        String ownerName = payload.get("ownerName").getAsString();

        this.maxPlayers = newMaxPlayers;
        this.isRoomOwner = playerNames.get(0).equals(ownerName);

        Platform.runLater(() -> {
            // ⭐ ẨN GAME OVER OVERLAY (nếu đang hiện)
            view.hideGameOverScreen();

            // ⭐ HIỆN THÔNG BÁO
            view.showTempMessage(message, "#FFA500");

            // ⭐ HIỆN LẠI OVERLAY CHỜ VỚI SỐ NGƯỜI MỚI
            view.showGameOverWithNewCount(newPlayerCount, newMaxPlayers, isRoomOwner);

            System.out.println("⚠️ Có người rời phòng! Còn " + newPlayerCount + "/" + newMaxPlayers);
        });
    }

    private void onForceExitRoom(JsonObject payload) {
        String message = payload.get("message").getAsString();

        Platform.runLater(() -> {
            // Hiện thông báo
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Thông báo");
            alert.setHeaderText("Phòng không đủ người");
            alert.setContentText(message);
            alert.showAndWait();

            // Về Dashboard
            app.showDashboard(app.getCurrentUsername());
        });
    }

    private void onChatReceived(JsonObject payload) {
        String from = payload.get("from").getAsString();
        String text = payload.get("text").getAsString();

        Platform.runLater(() -> {
            if (view != null) {
                view.addChatMessage(from, text);
            }
        });
    }

    /* ====================== GETTERS ====================== */

    public String getMyPosition() { return myPosition; }
    public List<String> getMyHand() { return myHand; }
    public List<String> getSelectedCards() { return selectedCards; }
    public boolean isMyTurn() { return currentPlayerId != null && currentPlayerId.equals(myPosition); }
    // Thêm vào cuối class GameController.java
    public NetworkClient getNetworkClient() {return client;}
    public GameView getView() {
        return view;
    }
    public boolean isRoomOwner() {
        return isRoomOwner;
    }

    public String getCurrentRoomId() {
        return currentRoomId;
    }

    public int getMaxPlayers() {
        return maxPlayers;
    }

    public AppController getAppController() {
        return app;
    }

    // Gửi request bắt đầu game từ Quick Play
    public void requestStartGameQuickPlay() {
        if (view != null) {
            view.hideQuickPlayOverlay();
        }
        client.send("START_GAME", new JsonObject());
    }
    public Map<String, Integer> getPlayerPoints() {
        return playerPoints;
    }
}