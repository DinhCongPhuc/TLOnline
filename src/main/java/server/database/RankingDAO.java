package main.java.server.database;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RankingDAO {

    /**
     * KHỞI TẠO STATS CHO USER MỚI
     */
    public void initUserStats(int userId) {
        String sql = "CALL init_user_stats(?)";

        try (Connection conn = DatabaseConnection.getConnection();
             CallableStatement stmt = conn.prepareCall(sql)) {

            stmt.setInt(1, userId);
            stmt.execute();

            System.out.println("✅ Khởi tạo stats cho user ID: " + userId);

        } catch (SQLException e) {
            System.err.println("❌ Lỗi khởi tạo stats: " + e.getMessage());
        }
    }

    /**
     * LƯU KẾT QUẢ VÁN ĐẤU + TÍNH ĐIỂM
     */
    public void saveMatchResult(int matchId, int winnerId, List<Integer> loserIds, int playerCount) {
        try (Connection conn = DatabaseConnection.getConnection()) {

            // BƯỚC 1: Cập nhật bảng matches
            String updateMatch = "UPDATE matches SET winner_id = ?, ended_at = NOW(), player_count = ? WHERE match_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(updateMatch)) {
                ps.setInt(1, winnerId);
                ps.setInt(2, playerCount);
                ps.setInt(3, matchId);
                ps.executeUpdate();
            }

            // BƯỚC 2: Tính điểm
            int winnerPoints = calculateWinnerPoints(playerCount);
            int loserPoints = calculateLoserPoints(playerCount);

            // BƯỚC 3: Cập nhật người thắng
            updateWinnerStats(conn, winnerId, winnerPoints);
            insertMatchResult(conn, matchId, winnerId, 1, 0, winnerPoints);

            // BƯỚC 4: Cập nhật người thua
            int position = 2;
            for (int loserId : loserIds) {
                updateLoserStats(conn, loserId, loserPoints);
                insertMatchResult(conn, matchId, loserId, position++, 0, -loserPoints);
            }

            System.out.println("✅ Lưu kết quả match " + matchId + " - Winner: " + winnerId);

        } catch (SQLException e) {
            System.err.println("❌ Lỗi lưu kết quả: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * TÍNH ĐIỂM THẮNG (Dựa vào số người chơi)
     */
    private int calculateWinnerPoints(int playerCount) {
        return switch (playerCount) {
            case 2 -> 30;  // Chơi 2 người: +30 điểm
            case 3 -> 40;  // Chơi 3 người: +40 điểm
            case 4 -> 50;  // Chơi 4 người: +50 điểm
            default -> 25;
        };
    }

    /**
     * TÍNH ĐIỂM THUA
     */
    private int calculateLoserPoints(int playerCount) {
        return switch (playerCount) {
            case 2 -> 20;  // Thua 2 người: -20 điểm
            case 3 -> 15;  // Thua 3 người: -15 điểm
            case 4 -> 15;  // Thua 4 người: -15 điểm
            default -> 10;
        };
    }

    /**
     * CẬP NHẬT STATS NGƯỜI THẮNG
     */
    private void updateWinnerStats(Connection conn, int userId, int points) throws SQLException {
        String sql = """
            UPDATE user_stats 
            SET current_points = current_points + ?,
                total_wins = total_wins + 1,
                total_matches = total_matches + 1,
                win_streak = win_streak + 1,
                longest_win_streak = GREATEST(longest_win_streak, win_streak + 1),
                highest_points = GREATEST(highest_points, current_points + ?),
                last_played = NOW()
            WHERE user_id = ?
            """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, points);
            ps.setInt(2, points);
            ps.setInt(3, userId);
            ps.executeUpdate();
        }
    }

    /**
     * CẬP NHẬT STATS NGƯỜI THUA
     */
    private void updateLoserStats(Connection conn, int userId, int points) throws SQLException {
        String sql = """
            UPDATE user_stats 
            SET current_points = GREATEST(0, current_points - ?),
                total_losses = total_losses + 1,
                total_matches = total_matches + 1,
                win_streak = 0,
                last_played = NOW()
            WHERE user_id = ?
            """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, points);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    /**
     * LƯU KẾT QUẢ CHI TIẾT
     */
    private void insertMatchResult(Connection conn, int matchId, int userId,
                                   int position, int cardsLeft, int points) throws SQLException {
        String sql = "INSERT INTO match_results (match_id, user_id, position, cards_left, points_earned) VALUES (?, ?, ?, ?, ?)";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, matchId);
            ps.setInt(2, userId);
            ps.setInt(3, position);
            ps.setInt(4, cardsLeft);
            ps.setInt(5, points);
            ps.executeUpdate();
        }
    }

    /**
     * LẤY TOP PLAYERS (BẢNG XẾP HẠNG)
     */
    public List<Map<String, Object>> getTopPlayers(int limit) {
        List<Map<String, Object>> leaderboard = new ArrayList<>();
        String sql = "SELECT * FROM global_leaderboard LIMIT ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, limit);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                Map<String, Object> player = new HashMap<>();
                player.put("ranking", rs.getInt("ranking"));
                player.put("username", rs.getString("username"));
                player.put("points", rs.getInt("current_points"));
                player.put("totalMatches", rs.getInt("total_matches"));
                player.put("wins", rs.getInt("total_wins"));
                player.put("losses", rs.getInt("total_losses"));
                player.put("winRate", rs.getDouble("win_rate"));
                player.put("winStreak", rs.getInt("win_streak"));
                player.put("tier", rs.getString("tier_name"));
                player.put("tierIcon", rs.getString("tier_icon"));

                leaderboard.add(player);
            }

            System.out.println("📊 Lấy top " + limit + " players: " + leaderboard.size() + " kết quả");

        } catch (SQLException e) {
            System.err.println("❌ Lỗi lấy leaderboard: " + e.getMessage());
        }

        return leaderboard;
    }

    /**
     * LẤY STATS CÁ NHÂN
     */
    public Map<String, Object> getUserStats(int userId) {
        String sql = """
            SELECT 
                u.username,
                s.current_points,
                s.total_matches,
                s.total_wins,
                s.total_losses,
                s.win_streak,
                s.longest_win_streak,
                s.highest_points,
                t.tier_name,
                t.tier_icon,
                (SELECT ranking FROM global_leaderboard WHERE id = ?) as ranking
            FROM users u
            JOIN user_stats s ON u.id = s.user_id
            JOIN ranking_tiers t ON s.current_points BETWEEN t.min_points AND t.max_points
            WHERE u.id = ?
            """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ps.setInt(2, userId);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                Map<String, Object> stats = new HashMap<>();
                stats.put("username", rs.getString("username"));
                stats.put("currentPoints", rs.getInt("current_points"));
                stats.put("totalMatches", rs.getInt("total_matches"));
                stats.put("wins", rs.getInt("total_wins"));
                stats.put("losses", rs.getInt("total_losses"));
                stats.put("winStreak", rs.getInt("win_streak"));
                stats.put("longestStreak", rs.getInt("longest_win_streak"));
                stats.put("highestPoints", rs.getInt("highest_points"));
                stats.put("tier", rs.getString("tier_name"));
                stats.put("tierIcon", rs.getString("tier_icon"));
                stats.put("ranking", rs.getObject("ranking"));

                double winRate = rs.getInt("total_matches") > 0
                        ? (rs.getInt("total_wins") * 100.0 / rs.getInt("total_matches"))
                        : 0.0;
                stats.put("winRate", Math.round(winRate * 100.0) / 100.0);

                return stats;
            }

        } catch (SQLException e) {
            System.err.println("❌ Lỗi lấy stats: " + e.getMessage());
        }

        return null;
    }

    /**
     * LẤY LỊCH SỬ ĐẤU GẦN NHẤT
     */
    public List<Map<String, Object>> getRecentMatches(int userId, int limit) {
        List<Map<String, Object>> matches = new ArrayList<>();
        String sql = """
            SELECT 
                m.match_id,
                m.ended_at,
                m.player_count,
                mr.position,
                mr.points_earned,
                (SELECT username FROM users WHERE id = m.winner_id) as winner_name
            FROM match_results mr
            JOIN matches m ON mr.match_id = m.match_id
            WHERE mr.user_id = ?
            ORDER BY m.ended_at DESC
            LIMIT ?
            """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ps.setInt(2, limit);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                Map<String, Object> match = new HashMap<>();
                match.put("matchId", rs.getInt("match_id"));
                match.put("date", rs.getTimestamp("ended_at"));
                match.put("playerCount", rs.getInt("player_count"));
                match.put("position", rs.getInt("position"));
                match.put("points", rs.getInt("points_earned"));
                match.put("winner", rs.getString("winner_name"));

                matches.add(match);
            }

        } catch (SQLException e) {
            System.err.println("❌ Lỗi lấy lịch sử: " + e.getMessage());
        }

        return matches;
    }
}