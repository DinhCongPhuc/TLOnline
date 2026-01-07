package main.java.server.model;

import com.google.gson.*;
import javafx.application.Platform;
import main.java.server.database.RankingDAO;

import java.util.*;

public class Game {
    private final Room room;
    private final List<String> deck = new ArrayList<>();
    private int currentIdx = 0;
    private List<String> lastPlay = null;
    private final Gson gson;
    private int consecutivePass = 0;
    private boolean isFirstTurn = true;
    private int lastPlayPlayerIdx = -1;
    private Player lastWinner = null;
    private int readyForNextRound = 0;
    private final Set<Integer> skippedPlayers = new HashSet<>();

    // ⭐ THÊM BIẾN LƯU SỐ NGƯỜI CHƠI
    private int playersCount;

    public Game(Room room, Gson gson) {
        this.room = room;
        this.gson = gson;
        this.playersCount = room.getPlayers().size(); // ⭐ LƯU NGAY KHI TẠO GAME
    }

    public void start() {
        initDeck();
        Collections.shuffle(deck);

        playersCount = room.getPlayers().size(); // ⭐ CẬP NHẬT LẠI
        int cardsPerPlayer = 13;

        List<String> playerNames = new ArrayList<>();
        for (Player pl : room.getPlayers()) {
            playerNames.add(pl.getName() == null ? "Player" : pl.getName());
        }

        // CHIA BÀI
        for (Player p : room.getPlayers()) {
            p.getHand().clear();
            for (int j = 0; j < cardsPerPlayer; j++) {
                if (!deck.isEmpty()) {
                    p.getHand().add(new Card(deck.remove(0)));
                }
            }
            System.out.println("✅ " + p.getName() + " nhận " + p.getHand().size() + " lá bài");
        }

        // TÌM NGƯỜI ĐÁNH ĐẦU TIÊN
        int firstPlayerIndex = findFirstPlayer();
        if (firstPlayerIndex == -1) {
            System.out.println("⚠️ Không tìm thấy người đánh đầu, mặc định p1");
            firstPlayerIndex = 0;
        }

        currentIdx = firstPlayerIndex;
        lastPlayPlayerIdx = firstPlayerIndex;

        // GỬI GAME_START CHO TẤT CẢ
        for (int i = 0; i < playersCount; i++) {
            Player p = room.getPlayers().get(i);

            JsonObject payload = new JsonObject();
            payload.add("yourCards", gson.toJsonTree(p.getHandAsStringList()));
            payload.add("playerNames", gson.toJsonTree(playerNames));
            payload.addProperty("position", "p" + (i + 1));
            payload.addProperty("firstPlayerId", "p" + (firstPlayerIndex + 1));
            payload.addProperty("playersCount", playersCount);

            JsonObject msg = new JsonObject();
            msg.addProperty("type", "GAME_START");
            msg.add("payload", payload);
            p.getOut().println(gson.toJson(msg));
        }

        lastPlay = null;
        consecutivePass = 0;
        isFirstTurn = true;

        System.out.println("🎮 Game bắt đầu với " + playersCount + " người! Mỗi người 13 lá. Người đánh trước: p" + (firstPlayerIndex + 1));
        broadcastState();
    }

    public String getCurrentPlayerPosition() {
        return "p" + (currentIdx + 1);
    }

    private void initDeck() {
        deck.clear();
        String[] ranks = {"3","4","5","6","7","8","9","10","J","Q","K","A","2"};
        String[] suits = {"S","C","D","H"};
        for (String r : ranks) for (String s : suits) deck.add(r + s);
    }

    public void processPlay(Player p, List<String> cards) {
        if (room.getPlayers().get(currentIdx) != p) {
            sendPlayResult(p, false, "Không phải lượt của bạn!");
            return;
        }

        List<String> playerHandCodes = p.getHandAsStringList();
        if (!playerHandCodes.containsAll(cards)) {
            sendPlayResult(p, false, "Bạn không có những lá bài này!");
            return;
        }

        if (!isValidMove(cards, lastPlay)) {
            sendPlayResult(p, false, "Bộ bài không hợp lệ hoặc không chặn được!");
            return;
        }

        List<String> finalCards = new ArrayList<>(cards);

        removeCardsFromPlayer(p, cards);
        lastPlay = new ArrayList<>(cards);
        lastPlayPlayerIdx = currentIdx;
        consecutivePass = 0;
        isFirstTurn = false;

        if (p.getHand().isEmpty()) {
            lastWinner = p;

            String winnerPos = "p" + (currentIdx + 1);
            broadcastState("play", winnerPos);

            sendPlayResult(p, true, "Chúc mừng! Bạn đã chiến thắng!");

            new Thread(() -> {
                try {
                    Thread.sleep(1500);

                    JsonObject revealPayload = new JsonObject();
                    JsonObject hands = new JsonObject();

                    for (int i = 0; i < playersCount; i++) {
                        Player pl = room.getPlayers().get(i);
                        String pos = "p" + (i + 1);
                        JsonArray playerHandArr = new JsonArray();

                        if (pl != p) {
                            for (Card c : pl.getHand()) {
                                playerHandArr.add(c.getCode());
                            }
                        }
                        hands.add(pos, playerHandArr);
                    }

                    revealPayload.add("hands", hands);
                    revealPayload.addProperty("winnerPosition", winnerPos);
                    revealPayload.add("winningCards", gson.toJsonTree(finalCards));

                    room.broadcast("REVEAL_ALL_HANDS", revealPayload);

                    Thread.sleep(5000);
                    declareWinner(p);

                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }).start();

            return;
        }

        sendPlayResult(p, true, "Đánh thành công!");

        String lastActionPlayerId = "p" + (currentIdx + 1);

        // ⭐ SỬA: DÙNG playersCount THAY VÌ 4
        currentIdx = (currentIdx + 1) % playersCount;

        broadcastState("play", lastActionPlayerId);
    }

    public void processPass(Player p) {
        if (room.getPlayers().get(currentIdx) != p) {
            sendPlayResult(p, false, "Không phải lượt của bạn!");
            return;
        }

        // ⭐ SỬA: BỎ KIỂM TRA 3 BÍCH CHO VÁN ĐẦU
        // Vì giờ người có lá nhỏ nhất đánh, không nhất thiết có 3 Bích

        skippedPlayers.add(currentIdx);
        consecutivePass++;

        String lastActionPlayerId = "p" + (currentIdx + 1);

        // ⭐ SỬA: NẾU TẤT CẢ TRỪ 1 NGƯỜI ĐÃ BỎ LƯỢT → VÒNG MỚI
        if (consecutivePass >= playersCount - 1) {
            currentIdx = lastPlayPlayerIdx;
            resetRound();
            return;
        }

        // ⭐ SỬA: CHUYỂN LƯỢT CHO NGƯỜI TIẾP THEO (DÙNG playersCount)
        int startIdx = currentIdx;
        do {
            currentIdx = (currentIdx + 1) % playersCount;
            if (currentIdx == startIdx) {
                currentIdx = lastPlayPlayerIdx;
                resetRound();
                return;
            }
        } while (skippedPlayers.contains(currentIdx));

        broadcastState("pass", lastActionPlayerId);
    }

    private void removeCardsFromPlayer(Player p, List<String> cards) {
        List<Card> toRemove = new ArrayList<>();
        for (String cardCode : cards) {
            for (Card c : p.getHand()) {
                if (c.getCode().equals(cardCode)) {
                    toRemove.add(c);
                    break;
                }
            }
        }
        p.getHand().removeAll(toRemove);
    }

    private void sendPlayResult(Player p, boolean success, String message) {
        JsonObject payload = new JsonObject();
        payload.addProperty("success", success);
        payload.addProperty("message", message);

        JsonObject msg = new JsonObject();
        msg.addProperty("type", "PLAY_RESULT");
        msg.add("payload", payload);
        p.getOut().println(gson.toJson(msg));
    }

    public void broadcastState(String actionType, String lastActionPlayerId) {
        JsonObject payload = new JsonObject();

        payload.addProperty("currentPlayerId", "p" + (currentIdx + 1));
        payload.addProperty("actionType", actionType);
        payload.addProperty("lastActionPlayerId", lastActionPlayerId);

        JsonArray lastPlayArr = new JsonArray();
        if (lastPlay != null) {
            lastPlay.forEach(card -> lastPlayArr.add(card));
        }
        payload.add("lastPlay", lastPlayArr.isEmpty() ? null : lastPlayArr);

        JsonObject handSizes = new JsonObject();
        List<Player> players = new ArrayList<>(room.getPlayers());

        // ⭐ SỬA: DÙNG playersCount
        for (int i = 0; i < playersCount; i++) {
            handSizes.addProperty("p" + (i + 1), players.get(i).getHand().size());
        }
        payload.add("handSizes", handSizes);

        room.broadcast("GAME_STATE", payload);
    }

    public void broadcastState() {
        broadcastState("play", getCurrentPlayerPosition());
    }

    // =============== LUẬT ĐÁNH CHÍNH ===============
    private boolean isValidMove(List<String> cards, List<String> lastPlay) {
        if (cards.isEmpty()) return false;

        // ⭐ VÁN ĐẦU: Đánh tự do
        if (isFirstTurn) {
            return isValidCombination(cards);
        }

        // ⭐ LƯỢT MỚI (không có bài giữa bàn): Đánh tự do
        if (lastPlay == null || lastPlay.isEmpty()) {
            return isValidCombination(cards);
        }

        // ⭐ KIỂM TRA BỘ BÀI HỢP LỆ
        if (!isValidCombination(cards)) return false;

        // ⭐ CÙNG SIZE: So sánh lá lớn nhất
        if (cards.size() == lastPlay.size()) {
            Card maxNew = getMaxCard(cards);
            Card maxLast = getMaxCard(lastPlay);
            return compareCards(maxNew, maxLast) > 0;
        }

        // ⭐ KHÁC SIZE: Chỉ cho phép CHẶN ĐẶC BIỆT
        return canBeatWithSpecialCombination(cards, lastPlay);
    }

    // HÀM MỚI: Kiểm tra chặn đặc biệt
    private boolean canBeatWithSpecialCombination(List<String> cards, List<String> lastPlay) {

        // ⭐ TỨ QUÝ chặn được: ĐÔI 2, 3 ĐÔI THÔNG
        if (isFourOfAKind(cards)) {
            // Chặn tứ quý khác → So sánh rank
            if (isFourOfAKind(lastPlay)) {
                Card maxNew = getMaxCard(cards);
                Card maxLast = getMaxCard(lastPlay);
                return compareCards(maxNew, maxLast) > 0;
            }

            // Chặn đôi 2
            if (isPair(lastPlay) && containsTwo(lastPlay)) {
                return true;
            }

            // Chặn 3 đôi thông
            if (isThreePairs(lastPlay)) {
                return true;
            }

            return false;
        }

        // ⭐ 3 ĐÔI THÔNG chặn được: 1 CÂY 2 (1 lá lẻ con 2)
        if (isThreePairs(cards)) {
            // Chặn 3 đôi thông khác → So sánh lá lớn nhất
            if (isThreePairs(lastPlay)) {
                Card maxNew = getMaxCard(cards);
                Card maxLast = getMaxCard(lastPlay);
                return compareCards(maxNew, maxLast) > 0;
            }

            // ⭐ Chặn 1 CÂY 2 (1 lá lẻ)
            if (lastPlay.size() == 1 && containsTwo(lastPlay)) {
                return true;
            }

            return false;
        }

        // ⭐ SẢNH chỉ chặn SẢNH (cùng số lá, lớn hơn)
        return false;
    }

    private boolean isValidCombination(List<String> cards) {
        if (cards.size() == 0) return false;
        sortCards(cards);

        // 1 LÁ: Luôn hợp lệ
        if (cards.size() == 1) return true;

        // 2 LÁ: Phải là đôi
        if (cards.size() == 2) return isPair(cards);

        // 3 LÁ: Sám cô hoặc sảnh 3 lá
        if (cards.size() == 3) {
            return isThreeOfAKind(cards) || isStraight(cards);
        }

        // 4 LÁ: Tứ quý hoặc sảnh 4 lá
        if (cards.size() == 4) {
            return isFourOfAKind(cards) || isStraight(cards);
        }

        // 5 LÁ: Chỉ là sảnh
        if (cards.size() == 5) {
            return isStraight(cards);
        }

        // 6 LÁ: 3 đôi thông hoặc sảnh 6 lá
        if (cards.size() == 6) {
            return isThreePairs(cards) || isStraight(cards);
        }

        // 7+ LÁ: Chỉ là sảnh
        if (cards.size() >= 7) {
            return isStraight(cards);
        }

        return false;
    }

    private void sortCards(List<String> cards) {
        cards.sort((a, b) -> {
            Card ca = new Card(a);
            Card cb = new Card(b);
            return compareCards(ca, cb);
        });
    }

    private int compareCards(Card c1, Card c2) {
        if (c1.getRank() != c2.getRank()) {
            return c1.getRank().ordinal() - c2.getRank().ordinal();
        }
        return c1.getSuit().ordinal() - c2.getSuit().ordinal();
    }

    private Card getMaxCard(List<String> cards) {
        Card max = new Card(cards.get(0));
        for (String code : cards) {
            Card c = new Card(code);
            if (compareCards(c, max) > 0) max = c;
        }
        return max;
    }

    private boolean isPair(List<String> cards) {
        if (cards.size() != 2) return false;
        return new Card(cards.get(0)).getRank() == new Card(cards.get(1)).getRank();
    }

    private boolean isThreeOfAKind(List<String> cards) {
        if (cards.size() != 3) return false;
        Card.Rank r = new Card(cards.get(0)).getRank();
        return new Card(cards.get(1)).getRank() == r && new Card(cards.get(2)).getRank() == r;
    }

    private boolean isFourOfAKind(List<String> cards) {
        if (cards.size() != 4) return false;
        Card.Rank r = new Card(cards.get(0)).getRank();
        return cards.stream().allMatch(code -> new Card(code).getRank() == r);
    }

    private boolean isStraight(List<String> cards) {
        // ⭐ SẢNH TỐI THIỂU 3 LÁ (3-4-5, 4-5-6, ...)
        if (cards.size() < 3) return false;

        Card prev = new Card(cards.get(0));
        for (int i = 1; i < cards.size(); i++) {
            Card curr = new Card(cards.get(i));
            // Kiểm tra liên tiếp: rank hiện tại = rank trước + 1
            if (curr.getRank().ordinal() != prev.getRank().ordinal() + 1) {
                return false;
            }
            prev = curr;
        }
        return true;
    }

    private boolean isStraightFlush(List<String> cards) {
        if (!isStraight(cards)) return false;
        Card.Suit suit = new Card(cards.get(0)).getSuit();
        return cards.stream().allMatch(code -> new Card(code).getSuit() == suit);
    }

    private boolean isThreePairs(List<String> cards) {
        // ⭐ 3 ĐÔI THÔNG = ĐÚNG 6 LÁ (3 đôi liên tiếp: 3-3-4-4-5-5)
        if (cards.size() != 6) return false;

        // Kiểm tra từng cặp 2 lá
        for (int i = 0; i < 6; i += 2) {
            if (!isPair(cards.subList(i, i + 2))) {
                return false;
            }

            // Kiểm tra liên tiếp giữa các đôi
            if (i > 0) {
                Card prev = new Card(cards.get(i - 1));
                Card curr = new Card(cards.get(i));
                if (curr.getRank().ordinal() != prev.getRank().ordinal() + 1) {
                    return false;
                }
            }
        }
        return true;
    }

    // ⭐ XÓA HÀM isMultiplePairs() - KHÔNG CÒN DÙNG NỮA

    private boolean containsTwo(List<String> cards) {
        return cards.stream().anyMatch(code -> new Card(code).getRank() == Card.Rank.TWO);
    }

    private void declareWinner(Player winner) {
        System.out.println("Gửi GAME_OVER cho tất cả: Winner = " + winner.getName());
        lastWinner = winner;
        readyForNextRound = 0;

        saveMatchResultToDB(winner);

        JsonObject payload = new JsonObject();
        payload.addProperty("winner", winner.getName());
        payload.addProperty("message", winner.getName() + " ĐÃ CHIẾN THẮNG VÁN NÀY!!!");

        room.broadcast("GAME_OVER", payload);

        room.getPlayers().forEach(pl -> {
            pl.getHand().clear();
            pl.setReady(false);
        });

        System.out.println("VÁN KẾT THÚC! Người thắng: " + winner.getName());
    }

    // ⭐ THAY THẾ METHOD playerReadyForNextRound() TRONG Game.java

    public void playerReadyForNextRound(Player p) {
        if (lastWinner == null) {
            System.out.println("Lỗi: lastWinner = null, không thể bắt đầu ván mới!");
            lastWinner = room.getPlayers().get(0);
            return;
        }

        if (p.isReady()) {
            return;
        }

        p.setReady(true);
        readyForNextRound++;

        // ⭐ CẬP NHẬT playersCount THEO SỐ NGƯỜI HIỆN TẠI
        int currentPlayersCount = room.getPlayers().size();

        System.out.println(p.getName() + " đã sẵn sàng! (" + readyForNextRound + "/" + currentPlayersCount + ")");

        JsonObject payload = new JsonObject();
        payload.addProperty("playerName", p.getName());
        payload.addProperty("readyCount", readyForNextRound);
        payload.addProperty("maxPlayers", currentPlayersCount); // ⭐ THÊM maxPlayers

        room.broadcast("NEXT_ROUND_READY", payload);

        // ⭐ KHI ĐỦ NGƯỜI READY → BẮT ĐẦU VÁN MỚI
        if (readyForNextRound >= currentPlayersCount) {
            System.out.println("Đủ " + currentPlayersCount + " NGƯỜI READY → BẮT ĐẦU VÁN MỚI!");
            startNewRound();
        }
    }

    private void startNewRound() {
        readyForNextRound = 0;
        room.getPlayers().forEach(pl -> pl.setReady(false));

        room.setGame(new Game(room, gson));

        Game newGame = room.getGame();
        newGame.isFirstTurn = false;
        newGame.lastPlay = null;
        newGame.playersCount = room.getPlayers().size(); // ⭐ CẬP NHẬT playersCount

        newGame.initDeck();
        Collections.shuffle(newGame.deck);

        List<Player> players = room.getPlayers();
        int cardsPerPlayer = 13;

        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);
            p.getHand().clear();
            for (int j = 0; j < cardsPerPlayer; j++) {
                if (!newGame.deck.isEmpty()) {
                    p.getHand().add(new Card(newGame.deck.remove(0)));
                }
            }
            System.out.println("✅ " + p.getName() + " nhận " + p.getHand().size() + " lá bài (ván mới)");
        }

        int firstPlayerIndex = players.indexOf(lastWinner);
        if (firstPlayerIndex == -1) {
            System.out.println("Lỗi: Không tìm thấy lastWinner!");
            firstPlayerIndex = 0;
        }

        newGame.currentIdx = firstPlayerIndex;
        newGame.lastPlayPlayerIdx = firstPlayerIndex;
        newGame.lastPlay = null;
        newGame.consecutivePass = 0;
        newGame.isFirstTurn = false;

        List<String> playerNames = players.stream().map(Player::getName).toList();

        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);

            JsonObject payload = new JsonObject();
            payload.add("yourCards", gson.toJsonTree(p.getHandAsStringList()));
            payload.add("playerNames", gson.toJsonTree(playerNames));
            payload.addProperty("position", "p" + (i + 1));
            payload.addProperty("firstPlayerId", "p" + (firstPlayerIndex + 1));
            payload.addProperty("playersCount", newGame.playersCount); // ⭐ DÙNG playersCount MỚI

            JsonObject msg = new JsonObject();
            msg.addProperty("type", "GAME_START");
            msg.add("payload", payload);

            p.getOut().println(gson.toJson(msg));
            System.out.println("✉️ Gửi GAME_START cho " + p.getName() + " - vị trí p" + (i + 1));
        }

        room.broadcast("NEW_ROUND_STARTED", null);
        newGame.broadcastState();

        System.out.println("🎮 VÁN MỚI với " + newGame.playersCount + " người! Mỗi người 13 lá. Người đánh trước: " + lastWinner.getName());
    }

    private void resetRound() {
        lastPlay = null;
        consecutivePass = 0;
        skippedPlayers.clear();

        JsonObject payload = new JsonObject();
        payload.addProperty("message", "Lượt mới – Đánh tự do!");
        room.broadcast("NEW_ROUND", payload);

        broadcastState("new_round", getCurrentPlayerPosition());
    }

    // ⭐ HÀM TÌM NGƯỜI ĐÁNH ĐẦU TIÊN
    private int findFirstPlayer() {
        // BƯỚC 1: Tìm người có 3 Bích
        for (int i = 0; i < playersCount; i++) {
            Player p = room.getPlayers().get(i);
            if (p.getHand().stream().anyMatch(c -> c.getCode().equals("3S"))) {
                System.out.println("✅ Người có 3 Bích: " + p.getName() + " (p" + (i + 1) + ")");
                return i;
            }
        }

        // BƯỚC 2: Không ai có 3 Bích → Tìm lá BÀI NHỎ NHẤT
        int smallestPlayerIdx = 0;
        Card smallestCard = null;

        for (int i = 0; i < playersCount; i++) {
            Player p = room.getPlayers().get(i);
            if (p.getHand().isEmpty()) continue;

            for (Card card : p.getHand()) {
                if (smallestCard == null || compareCards(card, smallestCard) < 0) {
                    smallestCard = card;
                    smallestPlayerIdx = i;
                }
            }
        }

        if (smallestCard != null) {
            Player firstPlayer = room.getPlayers().get(smallestPlayerIdx);
            System.out.println("✅ Không có 3 Bích → Người có lá nhỏ nhất: " +
                    firstPlayer.getName() + " (lá " + smallestCard.getCode() + ")");
            return smallestPlayerIdx;
        }

        System.out.println("⚠️ Không tìm thấy người đánh đầu!");
        return 0;
    }

    private void saveMatchResultToDB(Player winner) {
        try {
            RankingDAO rankingDAO = new RankingDAO();

            // Lấy match_id từ room
            int matchId = room.getMatchId();
            if (matchId == -1) {
                System.out.println("⚠️ Không có match_id, bỏ qua lưu kết quả");
                return;
            }

            // Lấy danh sách người thua
            List<Integer> loserIds = new ArrayList<>();
            for (Player p : room.getPlayers()) {
                if (p != winner) {
                    loserIds.add(p.getUserId());
                }
            }

            // Lưu kết quả + tính điểm
            int playerCount = room.getPlayers().size();
            rankingDAO.saveMatchResult(matchId, winner.getUserId(), loserIds, playerCount);

            System.out.println("✅ Đã lưu kết quả match " + matchId);

        } catch (Exception e) {
            System.err.println("❌ Lỗi lưu kết quả: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void resetReadyCount() {
        this.readyForNextRound = 0;
        System.out.println("🔄 Reset ready count về 0");
    }
}