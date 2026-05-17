package com.uet.auction.server.dao;

import com.uet.auction.server.util.DatabaseConnection;
import java.sql.*;
import java.text.SimpleDateFormat;

public class ChatDAO {

    public ChatDAO() {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                 "CREATE TABLE IF NOT EXISTS chat_messages (" +
                 "id INT AUTO_INCREMENT PRIMARY KEY, " +
                 "sender_username VARCHAR(100) NOT NULL, " +
                 "receiver_username VARCHAR(100) NOT NULL, " +
                 "message TEXT NOT NULL, " +
                 "sent_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)")) {
            stmt.executeUpdate();
        } catch (Exception e) { e.printStackTrace(); }
    }

    public boolean sendMessage(String sender, String receiver, String message) {
        String sql = "INSERT INTO chat_messages (sender_username, receiver_username, message) VALUES (?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, sender);
            stmt.setString(2, receiver);
            stmt.setString(3, message);
            return stmt.executeUpdate() > 0;
        } catch (Exception e) { e.printStackTrace(); return false; }
    }

    // Lấy toàn bộ tin nhắn giữa user và ADMIN, định dạng: sender|message|time;...
    public String getMessagesForUser(String username) {
        StringBuilder sb = new StringBuilder();
        String sql = "SELECT sender_username, message, sent_at FROM chat_messages " +
                     "WHERE (sender_username = ? AND receiver_username = 'ADMIN') " +
                     "   OR (sender_username = 'ADMIN' AND receiver_username = ?) " +
                     "ORDER BY sent_at ASC LIMIT 200";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            stmt.setString(2, username);
            try (ResultSet rs = stmt.executeQuery()) {
                SimpleDateFormat sdf = new SimpleDateFormat("HH:mm dd/MM");
                while (rs.next()) {
                    String sender  = rs.getString("sender_username");
                    String msg     = rs.getString("message").replace("|", "~").replace(";", ",");
                    String time    = sdf.format(rs.getTimestamp("sent_at"));
                    sb.append(sender).append("|").append(msg).append("|").append(time).append(";");
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
        return sb.toString();
    }

    // Admin: danh sách user đã nhắn tin, sắp xếp theo tin nhắn mới nhất
    public String getChatUserList() {
        StringBuilder sb = new StringBuilder();
        String sql = "SELECT chat_user, MAX(sent_at) as last_time " +
                     "FROM (SELECT CASE WHEN sender_username = 'ADMIN' THEN receiver_username " +
                     "                  ELSE sender_username END as chat_user, sent_at " +
                     "      FROM chat_messages) t " +
                     "GROUP BY chat_user ORDER BY last_time DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                sb.append(rs.getString("chat_user")).append(";");
            }
        } catch (Exception e) { e.printStackTrace(); }
        return sb.toString();
    }
}
