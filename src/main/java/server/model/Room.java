    package main.java.server.model;

    import com.google.gson.*;
    import main.java.server.database.DatabaseConnection;
    import main.java.server.database.RankingDAO;

    import java.sql.*;
    import java.util.*;

    public class Room {

        private String id;
        private String name;
        private List<Player> players = Collections.synchronizedList(new ArrayList<>());
        private RoomState state = RoomState.WAITING;
        private Game game;
        private Gson gson;
        private Player owner;
        private int dbId = -1;  // ID trong DB (INT)
        private int maxPlayers = 4;
        private int matchId = -1;


        public Room(String id, String name, Gson gson) {
            this.id = id;
            this.name = name;
            this.gson = gson;
        }

        public void setState(RoomState state) {
        this.state = state;
        }

        public void addPlayer(Player player) {
            // ⭐ KIỂM TRA TRÙNG TRƯỚC KHI THÊM
            for (Player p : players) {
                if (p.getName().equals(player.getName())) {
                    System.out.println("⚠️ Player '" + player.getName() + "' đã trong phòng!");
                    return;
                }
            }

            // ⭐ KIỂM TRA ĐẦY THEO maxPlayers (KHÔNG CỐ ĐỊNH 4)
            if (players.size() >= maxPlayers) {
                System.out.println("❌ Phòng đã đầy! (" + players.size() + "/" + maxPlayers + ")");
                return;
            }

            if (players.isEmpty()) {
                this.owner = player;
                System.out.println(player.getName() + " là chủ phòng!");
            }

            players.add(player);
            player.setCurrentRoom(this);
            System.out.println("Thêm '" + player.getName() + "' | Tổng: " + players.size() + "/" + maxPlayers);

            // Lưu vào DB
            String sql = "INSERT INTO room_players (room_id, user_id, seat_index, is_ready) VALUES (?, ?, ?, ?)";
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {

                ps.setInt(1, this.dbId);
                ps.setInt(2, player.getUserId());
                ps.setInt(3, players.size());
                ps.setInt(4, player.isReady() ? 1 : 0);
                ps.executeUpdate();

            } catch (SQLException e) {
                System.err.println("Lỗi lưu room_players: " + e.getMessage());
            }

            // ⭐ KHI ĐỦ NGƯỜI THEO maxPlayers → CHUYỂN SANG READY
            if (players.size() == maxPlayers) {
                state = RoomState.READY;
                broadcastReady();
            }

            broadcastRoomUpdate();
        }

        private void broadcastReady() {
            JsonObject payload = new JsonObject();
            payload.addProperty("ownerName", owner.getName());
            payload.addProperty("message", "Đủ " + maxPlayers + " người! Chờ chủ phòng bắt đầu...");
            payload.addProperty("maxPlayers", maxPlayers);

            broadcast("ROOM_READY", payload);
            System.out.println("✅ Phòng " + id + " đã đủ " + maxPlayers + " người!");
        }

        public void startGameFromOwner(Player requester) {
            if (state != RoomState.READY) {
                System.out.println("Phòng chưa sẵn sàng!");
                return;
            }
            if (owner != requester) {
                JsonObject err = new JsonObject();
                err.addProperty("message", "Chỉ chủ phòng mới được bắt đầu ván!");
                sendToPlayer(requester, "ERROR", err);
                return;
            }

            // CHỈ KHI CHỦ PHÒNG BẤM MỚI CHIA BÀI
            System.out.println("CHỦ PHÒNG " + owner.getName() + " ĐÃ BẤM BẮT ĐẦU!");
            state = RoomState.PLAYING;
            game = new Game(this, gson);
            game.start(); // ← Hàm chia bài + gửi GAME_START
        }

        public boolean hasPlayer(Player p) { return players.contains(p); }
        public List<String> playerNames() {
            List<String> l = new ArrayList<>();
            for (Player p: players) l.add(p.getName());
            return l;
        }
        public boolean allReadyAndFull() {
            // ⭐ SỬA: DÙNG maxPlayers, KHÔNG HARD-CODE 4
            return players.size() == maxPlayers &&
                    players.stream().allMatch(Player::isReady);
        }

        public void broadcast(String type, JsonElement payload) {
            JsonObject msg = new JsonObject();
            msg.addProperty("type", type);
            msg.add("payload", payload);

            String json = gson.toJson(msg);
            for (Player pl : players) {
                pl.getOut().println(json);
            }
        }

        public void startGame() {
            int playerCount = players.size();
            int maxPlayers = this.maxPlayers;

            System.out.println("BẮT ĐẦU GAME PHÒNG " + id + "! (" + playerCount + "/" + maxPlayers + " người)");

            try {
                String sql = "INSERT INTO matches (room_id, player_count, started_at) VALUES (?, ?, NOW())";
                try (Connection conn = DatabaseConnection.getConnection();
                     PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

                    ps.setInt(1, this.dbId);
                    ps.setInt(2, playerCount);
                    ps.executeUpdate();

                    ResultSet rs = ps.getGeneratedKeys();
                    if (rs.next()) {
                        this.matchId = rs.getInt(1);
                        System.out.println("✅ Tạo match ID: " + matchId);
                    }
                }
            } catch (SQLException e) {
                System.err.println("❌ Lỗi tạo match: " + e.getMessage());
            }

            this.state = RoomState.PLAYING;

            // Tạo game và chia bài ngay
            this.game = new Game(this, gson);
            this.game.start();

            List<Player> playerList = new ArrayList<>(players);

            if (playerList.size() < 2) {
                System.out.println("❌ Không đủ người chơi!");
                return;
            }

            // ⭐ LẤY ĐIỂM TỪ DATABASE
            RankingDAO rankingDAO = new RankingDAO();
            JsonObject playerPoints = new JsonObject();

            for (int i = 0; i < playerCount; i++) {
                Player p = playerList.get(i);
                Map<String, Object> stats = rankingDAO.getUserStats(p.getUserId());
                int points = stats != null ? (int) stats.get("currentPoints") : 0;

                String position = "p" + (i + 1);
                playerPoints.addProperty(position, points);

                System.out.println("🎯 " + p.getName() + " (" + position + "): " + points + " điểm");
            }

            // Tạo handSizes chung
            JsonObject handSizes = new JsonObject();
            for (int i = 0; i < playerCount; i++) {
                int actualCardCount = playerList.get(i).getHand().size();
                handSizes.addProperty("p" + (i + 1), actualCardCount);
                System.out.println("📊 p" + (i + 1) + " có " + actualCardCount + " lá");
            }

            // Gửi GAME_START riêng cho từng người
            for (int i = 0; i < playerCount; i++) {
                Player p = playerList.get(i);
                String myPos = "p" + (i + 1);

                JsonObject payload = new JsonObject();
                payload.addProperty("position", myPos);
                payload.addProperty("firstPlayerId", game.getCurrentPlayerPosition());
                payload.addProperty("playersCount", playerCount);

                JsonArray myCards = new JsonArray();
                p.getHand().forEach(c -> myCards.add(c.getCode()));
                payload.add("yourCards", myCards);

                JsonArray names = new JsonArray();
                playerList.forEach(pl -> names.add(pl.getName()));
                payload.add("playerNames", names);

                payload.add("handSizes", handSizes);

                // ⭐ THÊM ĐIỂM VÀO PAYLOAD
                payload.add("playerPoints", playerPoints);

                sendToPlayer(p, "GAME_START", payload);
                System.out.println("✉️  Gửi GAME_START cho " + p.getName() + ": " +
                        p.getHand().size() + " lá, điểm: " +
                        playerPoints.get(myPos).getAsInt());
            }

            // Gửi GAME_STATE đầu tiên
            broadcastGameState();
        }


        public void sendToPlayer(Player player, String type, JsonElement payload) {
            JsonObject msg = new JsonObject();
            msg.addProperty("type", type);
            msg.add("payload", payload);
            player.getOut().println(gson.toJson(msg));
        }

        public void broadcastGameState() {
            JsonObject payload = new JsonObject();
            payload.addProperty("currentPlayerId", game.getCurrentPlayerPosition());
            payload.add("lastPlay", new JsonArray());

            JsonObject handSizes = new JsonObject();
            List<Player> list = new ArrayList<>(players);
            for (int i = 0; i < list.size(); i++) {
                handSizes.addProperty("p" + (i + 1), list.get(i).getHand().size());
            }
            payload.add("handSizes", handSizes);

            broadcast("GAME_STATE", payload);
        }

        private void broadcastRoomUpdate() {
            JsonObject payload = new JsonObject();
            payload.addProperty("roomId", id);
            payload.addProperty("roomName", name);
            payload.addProperty("state", state.name());
            payload.addProperty("playerCount", players.size());
            payload.addProperty("maxPlayers", maxPlayers); // ⭐ THÊM DÒNG NÀY

            JsonArray names = new JsonArray();
            for (Player p : players) {
                names.add(p.getName());
            }
            payload.add("players", names);

            if (owner != null) {
                payload.addProperty("ownerName", owner.getName());
            }

            broadcast("ROOM_UPDATE", payload);
        }

        public void setOwner(Player newOwner) {
            this.owner = newOwner;
            System.out.println("👑 Chủ phòng mới của " + id + ": " + newOwner.getName());
        }

        // getters
        public RoomState getState() { return state; }
        public Game getGame() { return game; }
        public List<Player> getPlayers() { return players; }
        public String getId() {
            return id;
        }
        public Player getOwner() { return owner; }
        public String getName() { return name; }
        public int getDbId() { return dbId; }
        public void setDbId(int dbId) { this.dbId = dbId; }
        public void setDbRoomId(int id) { this.dbId = id; }
        public int getDbRoomId() { return dbId; }
        public void setGame(Game game) {
            this.game = game;
        }
        public int getMaxPlayers() { return maxPlayers; }
        public int getMatchId() {
            return matchId;
        }

        public void setMatchId(int id) {
            this.matchId = id;
        }

        public void setMaxPlayers(int maxPlayers) {
            this.maxPlayers = maxPlayers;
            System.out.println("🎮 Phòng " + id + " giới hạn: " + maxPlayers + " người");
        }

    }

