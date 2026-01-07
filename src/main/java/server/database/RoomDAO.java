package main.java.server.database;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class RoomDAO {

    /**
     * TẠO PHÒNG MỚI TRONG DATABASE
     * @param roomName - Tên phòng
     * @param ownerId - ID của chủ phòng (từ bảng users)
     * @param maxPlayers - Số người chơi tối đa (2, 3, hoặc 4)
     * @return room_id nếu thành công, -1 nếu thất bại
     */
    public int createRoom(String roomName, int ownerId, int maxPlayers) {
        String sql = "INSERT INTO rooms (room_name, owner_id, max_players, status) VALUES (?, ?, ?, 'WAITING')";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, roomName);
            ps.setInt(2, ownerId);
            ps.setInt(3, maxPlayers);

            int rows = ps.executeUpdate();

            if (rows > 0) {
                ResultSet rs = ps.getGeneratedKeys();
                if (rs.next()) {
                    int roomId = rs.getInt(1);
                    System.out.println("✅ Tạo phòng DB thành công: ID = " + roomId + ", maxPlayers = " + maxPlayers);
                    return roomId;
                }
            }
        } catch (SQLException e) {
            System.err.println("❌ Lỗi tạo phòng: " + e.getMessage());
            e.printStackTrace();
        }
        return -1;
    }

    /**
     * LẤY DANH SÁCH PHÒNG ĐANG CHỜ (WAITING hoặc READY)
     * @return List các Object[] với cấu trúc: [room_id, room_name, owner_name, player_count]
     */
    public List<Object[]> getActiveRooms() {
        List<Object[]> list = new ArrayList<>();

        // ⭐ SỬA SQL - DÙNG ĐÚNG owner_id + status viết thường
        String sql = """
            SELECT 
                r.room_id, 
                r.room_name, 
                u.username as owner_name, 
                COUNT(rp.user_id) as player_count
            FROM rooms r
            LEFT JOIN users u ON r.owner_id = u.id
            LEFT JOIN room_players rp ON r.room_id = rp.room_id
            WHERE r.status IN ('WAITING', 'READY', 'waiting', 'ready')
            GROUP BY r.room_id, r.room_name, u.username
            ORDER BY r.created_at DESC
            """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                list.add(new Object[]{
                        rs.getInt("room_id"),
                        rs.getString("room_name"),
                        rs.getString("owner_name"),
                        rs.getInt("player_count")
                });
            }

            System.out.println("📋 Lấy được " + list.size() + " phòng đang hoạt động");

        } catch (SQLException e) {
            System.err.println("❌ Lỗi lấy danh sách phòng: " + e.getMessage());
            e.printStackTrace();
        }
        return list;
    }

    /**
     * CẬP NHẬT TRẠNG THÁI PHÒNG
     * @param roomId - ID phòng
     * @param status - WAITING, READY, PLAYING, FINISHED
     */
    public void updateRoomStatus(int roomId, String status) {
        String sql = "UPDATE rooms SET status = ? WHERE room_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, status);
            ps.setInt(2, roomId);
            ps.executeUpdate();

            System.out.println("📝 Cập nhật phòng " + roomId + " → " + status);

        } catch (SQLException e) {
            System.err.println("❌ Lỗi cập nhật trạng thái phòng: " + e.getMessage());
        }
    }

    /**
     * XÓA PHÒNG (khi tất cả người chơi rời đi)
     * @param roomId - ID phòng cần xóa
     */
    public void deleteRoom(int roomId) {
        String sql = "DELETE FROM rooms WHERE room_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, roomId);
            int rows = ps.executeUpdate();

            if (rows > 0) {
                System.out.println("🗑️  Đã xóa phòng " + roomId);
            }

        } catch (SQLException e) {
            System.err.println("❌ Lỗi xóa phòng: " + e.getMessage());
        }
    }

    /**
     * LẤY THÔNG TIN PHÒNG THEO ID
     * @param roomId - ID phòng
     * @return Object[] [room_id, room_name, owner_id, max_players, status] hoặc null
     */
    public Object[] getRoomById(int roomId) {
        String sql = "SELECT room_id, room_name, owner_id, max_players, status " +
                "FROM rooms WHERE room_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, roomId);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                return new Object[]{
                        rs.getInt("room_id"),
                        rs.getString("room_name"),
                        rs.getInt("owner_id"),
                        rs.getInt("max_players"),
                        rs.getString("status")
                };
            }

        } catch (SQLException e) {
            System.err.println("❌ Lỗi lấy thông tin phòng: " + e.getMessage());
        }
        return null;
    }
}