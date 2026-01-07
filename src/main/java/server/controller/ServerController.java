package main.java.server.controller;

import com.google.gson.*;

import main.java.server.database.RankingDAO;
import main.java.server.database.RoomDAO;
import main.java.server.database.UserDAO;
import main.java.server.model.RoomState;
import main.java.server.view.ServerView;

import java.io.PrintWriter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import main.java.server.model.Room;  // ← THÊM DÒNG NÀY!
import main.java.server.model.Player; // ← VÀ DÒNG NÀY (nếu chưa có)


public class ServerController {
    private Map<String, Player> players = new ConcurrentHashMap<>();
    private Map<String, Room> rooms = new ConcurrentHashMap<>();
    private Gson gson = new Gson();
    private UserDAO userDAO = new UserDAO();  // ⭐ Dùng UserDAO
    private RoomDAO roomDAO = new RoomDAO();
    private RankingDAO rankingDAO = new RankingDAO();
    

    public void handleMessage(Player me, String line) {
        JsonObject msg = gson.fromJson(line, JsonObject.class);
        String type = msg.get("type").getAsString();
        JsonObject payload = msg.has("payload") ? msg.get("payload").getAsJsonObject() : new JsonObject();

        switch (type) {

            /* ============================
             *        REGISTER
             * ============================ */
            case "REGISTER": {
                RegisterPayload reg = gson.fromJson(payload, RegisterPayload.class);

                boolean success = userDAO.registerUser(reg.username, reg.password);

                if (success) {
                    send(me.getOut(), "REGISTER_OK",
                            gson.toJsonTree(Map.of("message", "Đăng ký thành công!")));
                } else {
                    send(me.getOut(), "REGISTER_FAIL",
                            gson.toJsonTree(Map.of("message", "Tên tài khoản đã tồn tại!")));
                }
                break;
            }

            /* ============================
             *          LOGIN
             * ============================ */
            case "LOGIN": {
                String user = payload.get("username").getAsString();
                String pass = payload.get("password").getAsString();

                boolean ok = userDAO.loginUser(user, pass);

                if (ok) {
                    me.setName(user);
                    me.setUserId(userDAO.getUserId(user));
                    send(me.getOut(), "LOGIN_OK",
                            gson.toJsonTree(Map.of("message", "Đăng nhập thành công!", "user", user)));
                } else {
                    send(me.getOut(), "LOGIN_FAIL",
                            gson.toJsonTree(Map.of("message", "Sai tài khoản hoặc mật khẩu!")));
                }
                break;
            }
            case "CREATE_ROOM": {
                String roomName = payload.get("roomName").getAsString();
                int maxPlayers = payload.has("maxPlayers") ? payload.get("maxPlayers").getAsInt() : 4; // ⭐ LẤY TỪ CLIENT
                int ownerId = me.getUserId();

                if (ownerId == -1) {
                    send(me.getOut(), "ERROR", gson.toJsonTree(Map.of("message", "Lỗi hệ thống!")));
                    break;
                }

                // Tạo phòng trong DB với maxPlayers
                int dbRoomId = roomDAO.createRoom(roomName, ownerId, maxPlayers);

                if (dbRoomId == -1) {
                    send(me.getOut(), "ERROR", gson.toJsonTree(Map.of("message", "Tạo phòng thất bại!")));
                    break;
                }

                // Tạo Room object trong RAM
                String roomIdStr = "room-" + dbRoomId;
                Room room = new Room(roomIdStr, roomName, gson);
                room.setDbRoomId(dbRoomId);
                room.setMaxPlayers(maxPlayers); // ⭐ SET maxPlayers
                room.addPlayer(me);
                me.setReady(true);

                rooms.put(roomIdStr, room);

                // Gửi về client
                JsonObject resPayload = new JsonObject();
                resPayload.addProperty("roomId", roomIdStr);
                resPayload.addProperty("roomName", roomName);
                resPayload.addProperty("maxPlayers", maxPlayers); // ⭐ GỬI VỀ
                send(me.getOut(), "ROOM_CREATED", resPayload);

                broadcastRoomUpdate(room);
                broadcastRoomList();

                System.out.println("✅ Tạo phòng: " + roomIdStr + " - Max: " + maxPlayers + " người");
                break;
            }


            case "JOIN_ROOM":
                String rid = payload.get("roomId").getAsString();
                System.out.println("🚪 '" + me.getName() + "' MUỐN VÀO: " + rid);

                Room rom = rooms.get(rid);
                if (rom == null) {
                    System.out.println("❌ PHÒNG KHÔNG TỒN TẠI: " + rid);
                    send(me.getOut(), "ERROR", gson.toJsonTree(Map.of("message", "Phòng không tồn tại!")));
                    break;
                }

                // ⭐ KIỂM TRA TRÙNG PLAYER
                for (Player p : rom.getPlayers()) {
                    if (p.getName().equals(me.getName())) {
                        System.out.println("⚠️ '" + me.getName() + "' ĐÃ TRONG PHÒNG!");
                        send(me.getOut(), "ERROR", gson.toJsonTree(Map.of("message", "Bạn đã trong phòng!")));
                        return;
                    }
                }

                int maxPlayers = rom.getMaxPlayers();
                if (rom.getPlayers().size() >= maxPlayers) {
                    System.out.println("❌ PHÒNG ĐÃ ĐẦY: " + rid + " (" + rom.getPlayers().size() + "/" + maxPlayers + ")");
                    send(me.getOut(), "ERROR", gson.toJsonTree(Map.of("message", "Phòng đã đầy!")));
                    break;
                }

                rom.addPlayer(me);
                System.out.println("✅ '" + me.getName() + "' VÀO THÀNH CÔNG | Tổng: " + rom.getPlayers().size() + "/" + maxPlayers);
                broadcastRoomUpdate(rom);
                break;

            case "READY": {
                System.out.println("✅ " + me.getName() + " READY");

                // TÌM VÀ SET READY
                for (Room r1 : rooms.values()) {
                    for (Player p : r1.getPlayers()) {
                        if (p == me) {
                            p.setReady(true);  // ← SET READY TRÊN SERVER!
                            System.out.println("✅ READY trong phòng: " + r1.getId());

                            // ⭐ GỬI ROOM_UPDATE SAU MỖI READY!
                            broadcastRoomUpdate(r1);

                            int maxPlayerss = r1.getMaxPlayers();
                            boolean allReady = r1.getPlayers().stream().allMatch(Player::isReady);

                            if (r1.getPlayers().size() == maxPlayerss && allReady) {
                                System.out.println("TẤT CẢ SẴN SÀNG → BẮT ĐẦU GAME!");
                                r1.startGame(); // ← Đảm bảo Room có method startGame() gửi GAME_START cho tất cả
                            }
                            return;
                        }
                    }
                }
                break;
            }

            case "QUICK_PLAY": {
                System.out.println("🎮 " + me.getName() + " yêu cầu QUICK PLAY");

                Room availableRoom = null;
                for (Room r : rooms.values()) {
                    if (r.getState() == RoomState.WAITING &&
                            r.getPlayers().size() < r.getMaxPlayers() && // ⭐ DÙNG getMaxPlayers()
                            !r.hasPlayer(me)) {
                        availableRoom = r;
                        break;
                    }
                }

                if (availableRoom == null) {
                    String rName = "Phòng #" + (rooms.size() + 1);
                    int owId = me.getUserId();

                    if (owId == -1) {
                        send(me.getOut(), "ERROR", gson.toJsonTree(Map.of("message", "Lỗi hệ thống!")));
                        break;
                    }

                    // QUICK PLAY LUÔN TẠO PHÒNG 4 NGƯỜI
                    int dbRId = roomDAO.createRoom(rName, owId, 4);
                    if (dbRId == -1) {
                        send(me.getOut(), "ERROR", gson.toJsonTree(Map.of("message", "Tạo phòng thất bại!")));
                        break;
                    }

                    String rIdStr = "room-" + dbRId;
                    availableRoom = new Room(rIdStr, rName, gson);
                    availableRoom.setDbRoomId(dbRId);
                    availableRoom.setMaxPlayers(4); // ⭐ QUICK PLAY = 4 NGƯỜI
                    availableRoom.addPlayer(me);
                    me.setReady(true);

                    rooms.put(rIdStr, availableRoom);
                    System.out.println("✅ Tạo phòng Quick Play: " + rIdStr);
                } else {
                    System.out.println("🚪 Tìm thấy phòng trống: " + availableRoom.getId() +
                            " (" + availableRoom.getPlayers().size() + "/" + availableRoom.getMaxPlayers() + ")");
                    availableRoom.addPlayer(me);
                }

                JsonObject playerPoints = new JsonObject();
                for (Player p : availableRoom.getPlayers()) {
                    Map<String, Object> stats = rankingDAO.getUserStats(p.getUserId());
                    int points = stats != null ? (int) stats.get("currentPoints") : 0;
                    playerPoints.addProperty(p.getName(), points);
                }

                // Gửi thông tin về
                JsonObject quickPlayPayload = new JsonObject();
                quickPlayPayload.addProperty("roomId", availableRoom.getId());
                quickPlayPayload.addProperty("roomName", availableRoom.getName());
                quickPlayPayload.addProperty("playerCount", availableRoom.getPlayers().size());
                quickPlayPayload.addProperty("maxPlayers", availableRoom.getMaxPlayers()); // ⭐
                quickPlayPayload.addProperty("isOwner", availableRoom.getOwner() == me);
                quickPlayPayload.add("playerPoints", playerPoints); // ⭐ THÊM ĐIỂM

                JsonArray playersArr = new JsonArray();
                for (Player p : availableRoom.getPlayers()) {
                    JsonObject playerObj = new JsonObject();
                    playerObj.addProperty("name", p.getName());
                    playerObj.addProperty("ready", p.isReady());
                    playersArr.add(playerObj);
                }
                quickPlayPayload.add("players", playersArr);

                send(me.getOut(), "QUICK_PLAY_SUCCESS", quickPlayPayload);

                broadcastRoomUpdate(availableRoom);
                broadcastRoomList();

                // ⭐ KIỂM TRA ĐỦ NGƯỜI THEO maxPlayers
                if (availableRoom.getPlayers().size() == availableRoom.getMaxPlayers()) {
                    availableRoom.setState(RoomState.READY);

                    JsonObject readyPayload = new JsonObject();
                    readyPayload.addProperty("ownerName", availableRoom.getOwner().getName());
                    readyPayload.addProperty("message", "Đủ " + availableRoom.getMaxPlayers() + " người! Chờ chủ phòng bắt đầu...");
                    readyPayload.addProperty("roomId", availableRoom.getId());
                    readyPayload.addProperty("maxPlayers", availableRoom.getMaxPlayers());

                    availableRoom.broadcast("ROOM_READY", readyPayload);

                    System.out.println("✅ Phòng " + availableRoom.getId() + " đã đủ " + availableRoom.getMaxPlayers() + " người");

                    broadcastRoomUpdate(availableRoom);
                }

                break;
            }


            case "START_GAME":
                Room roomm = findPlayerRoom(me);
                if (roomm != null) {
                    roomm.startGameFromOwner(me); // Chỉ chủ phòng mới được
                }
                break;

            case "PLAY": {
                Room rplay = findPlayerRoom(me);
                if (rplay != null && rplay.getGame() != null) {
                    List<String> cards = new ArrayList<>();
                    JsonArray arr = payload.getAsJsonArray("cards");
                    for (JsonElement e : arr) {
                        cards.add(e.getAsString());
                    }
                    rplay.getGame().processPlay(me, cards);
                }
                break;
            }

            case "PASS": {
                Room rpass = findPlayerRoom(me);
                if (rpass != null && rpass.getGame() != null) {
                    rpass.getGame().processPass(me);
                }
                break;
            }
//            case "CHAT":
//                Room rchat = findPlayerRoom(me);
//                if (rchat != null) {
//                    rchat.broadcast("CHAT_BROADCAST",
//                            gson.toJsonTree(Map.of("from", me.getName(), "text", payload.get("text").getAsString())));
//                }
//                break;

            case "NEXT_ROUND":
                Room room1 = me.getCurrentRoom();
                System.out.println("NEXT_ROUND from " + me.getName() + ": room = " + (room1 != null ? "OK" : "NULL"));
                if (room1 != null && room1.getGame() != null) {
                    room1.getGame().playerReadyForNextRound(me);
                } else {
                    System.out.println("LỖI: Room hoặc Game null khi NEXT_ROUND từ " + me.getName());
                }
                break;

            case "GET_LEADERBOARD" : {
                RankingDAO dao = new RankingDAO();
                int limit = payload.has("limit") ? payload.get("limit").getAsInt() : 50;

                List<Map<String, Object>> leaderboard = dao.getTopPlayers(limit);

                JsonObject response = new JsonObject();
                response.add("leaderboard", gson.toJsonTree(leaderboard));

                send(me.getOut(), "LEADERBOARD", response);
            }

            case "GET_MY_STATS" : {
                RankingDAO dao = new RankingDAO();
                Map<String, Object> stats = dao.getUserStats(me.getUserId());

                if (stats != null) {
                    send(me.getOut(), "MY_STATS", gson.toJsonTree(stats));
                } else {
                    send(me.getOut(), "ERROR", gson.toJsonTree(Map.of("message", "Không tìm thấy thống kê")));
                }
            }

            case "GET_MATCH_HISTORY" : {
                RankingDAO dao = new RankingDAO();
                int limit = payload.has("limit") ? payload.get("limit").getAsInt() : 10;

                List<Map<String, Object>> history = dao.getRecentMatches(me.getUserId(), limit);

                JsonObject response = new JsonObject();
                response.add("matches", gson.toJsonTree(history));

                send(me.getOut(), "MATCH_HISTORY", response);
            }

            // ⭐ THAY THẾ CASE "LEAVE_ROOM" TRONG handleMessage() CỦA ServerController.java

            case "LEAVE_ROOM": {
                System.out.println("🚪 " + me.getName() + " muốn thoát phòng");

                Room currentRoom = findPlayerRoom(me);
                if (currentRoom == null) {
                    send(me.getOut(), "ERROR", gson.toJsonTree(Map.of("message", "Bạn không ở trong phòng nào!")));
                    break;
                }

                // XÓA NGƯỜI CHƠI KHỎI PHÒNG
                currentRoom.getPlayers().remove(me);
                me.setCurrentRoom(null);
                me.setReady(false); // ⭐ RESET READY

                System.out.println("✅ " + me.getName() + " đã rời phòng. Còn lại: " +
                        currentRoom.getPlayers().size() + "/" + currentRoom.getMaxPlayers());

                // CẬP NHẬT maxPlayers = SỐ NGƯỜI HIỆN TẠI
                int newMaxPlayers = currentRoom.getPlayers().size();

                if (newMaxPlayers == 0) {
                    // ⭐ NẾU KHÔNG CÒN AI → XÓA PHÒNG
                    rooms.remove(currentRoom.getId());
                    System.out.println("❌ Phòng " + currentRoom.getId() + " đã trống, xóa phòng!");
                } else if (newMaxPlayers == 1) {
                    // ⭐ NẾU CHỈ CÒN 1 NGƯỜI → KHÔNG THỂ CHƠI TIẾP
                    rooms.remove(currentRoom.getId());

                    Player lastPlayer = currentRoom.getPlayers().get(0);
                    JsonObject payloaddd = new JsonObject();
                    payloaddd.addProperty("message", "Phòng không đủ người chơi. Tự động thoát về Dashboard.");

                    send(lastPlayer.getOut(), "FORCE_EXIT_ROOM", payloaddd);
                    System.out.println("⚠️ Phòng chỉ còn 1 người, buộc thoát!");
                } else {
                    // ⭐ CẬP NHẬT maxPlayers VỀ SỐ NGƯỜI CÒN LẠI
                    currentRoom.setMaxPlayers(newMaxPlayers);

                    // ⭐ RESET READY COUNT VỀ 0 CHO TẤT CẢ
                    for (Player p : currentRoom.getPlayers()) {
                        p.setReady(false);
                    }

                    // ⭐ RESET GAME STATE
                    if (currentRoom.getGame() != null) {
                        currentRoom.getGame().resetReadyCount();
                    }

                    // ⭐ CHUYỂN CHỦ PHÒNG NẾU NGƯỜI THOÁT LÀ CHỦ
                    if (currentRoom.getOwner() == me) {
                        Player newOwner = currentRoom.getPlayers().get(0);
                        currentRoom.setOwner(newOwner);
                        System.out.println("👑 Chủ phòng mới: " + newOwner.getName());
                    }

                    // ⭐ THÔNG BÁO CHO NGƯỜI CÒN LẠI
                    JsonObject payloadd = new JsonObject();
                    payloadd.addProperty("roomId", currentRoom.getId());
                    payloadd.addProperty("playerCount", newMaxPlayers);
                    payloadd.addProperty("maxPlayers", newMaxPlayers);
                    payloadd.addProperty("message", me.getName() + " đã rời phòng. Phòng giờ có " +
                            newMaxPlayers + " người.");
                    payloadd.addProperty("ownerName", currentRoom.getOwner().getName());

                    currentRoom.broadcast("PLAYER_LEFT", payloadd);

                    // ⭐ CẬP NHẬT TRẠNG THÁI PHÒNG
                    broadcastRoomUpdate(currentRoom);
                }

                broadcastRoomList();
                break;
            }

            case "CHAT": {
                Room rchat = findPlayerRoom(me);
                if (rchat != null) {
                    String chatText = payload.get("text").getAsString();

                    JsonObject chatPayload = new JsonObject();
                    chatPayload.addProperty("from", me.getName());
                    chatPayload.addProperty("text", chatText);

                    rchat.broadcast("CHAT_BROADCAST", chatPayload);

                    System.out.println("💬 " + me.getName() + ": " + chatText);
                } else {
                    send(me.getOut(), "ERROR", gson.toJsonTree(Map.of("message", "Bạn không ở trong phòng nào!")));
                }
                break;
            }
           default:
                send(me.getOut(), "ERROR",
                        gson.toJsonTree(Map.of("message", "Unknown type " + type)));
        }

        ServerView.log("Message from " + me.getName() + ": " + type);
    }

    private void send(PrintWriter out, String type, Object payload) {
        JsonObject msg = new JsonObject();
        msg.addProperty("type", type);
        msg.add("payload", gson.toJsonTree(payload));
        out.println(gson.toJson(msg));
    }


    private void broadcastRoomUpdate(Room r) {
        List<Map<String, Object>> playersInfo = new ArrayList<>();
        for (Player p : r.getPlayers()) {
            playersInfo.add(Map.of(
                    "name", p.getName(),
                    "ready", p.isReady()
            ));
        }

        // ⭐ THÊM maxPlayers VÀO PAYLOAD
        Map<String, Object> payload = new java.util.HashMap<>();
        payload.put("players", playersInfo);
        payload.put("status", r.getState().name());
        payload.put("roomId", r.getId());
        payload.put("playerCount", r.getPlayers().size());
        payload.put("maxPlayers", r.getMaxPlayers()); // ⭐ THÊM DÒNG NÀY

        r.broadcast("ROOM_UPDATE", gson.toJsonTree(payload));
    }
    private Room findPlayerRoom(Player p) {
        return rooms.values().stream().filter(r -> r.hasPlayer(p)).findFirst().orElse(null);
    }

    private void broadcastRoomList() {
        JsonArray roomArray = new JsonArray();

        List<Object[]> dbRooms = roomDAO.getActiveRooms();  // bạn đã có hàm này rồi đúng không?
        for (Object[] r : dbRooms) {
            JsonObject obj = new JsonObject();
            obj.addProperty("roomId", String.valueOf(r[0]));      // room_id từ DB
            obj.addProperty("roomName", (String) r[1]);
            obj.addProperty("ownerName", (String) r[2]);
            obj.addProperty("playerCount", (Integer) r[3]);
            roomArray.add(obj);
        }

        JsonObject payload = new JsonObject();
        payload.add("rooms", roomArray);

        // Gửi cho tất cả người chơi (kể cả đang ở lobby)
        for (Player p : players.values()) {
            if (p.getOut() != null) {
                send(p.getOut(), "ROOM_LIST", payload);
            }
        }
    }

    public void addPlayer(Player p) {
        players.put(p.getId(), p);
    }
}

