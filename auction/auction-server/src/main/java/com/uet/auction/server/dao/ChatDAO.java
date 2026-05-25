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
    // Format mỗi entry: username|role|lastMessage
    public String getChatUserList() {
        StringBuilder sb = new StringBuilder();
        String sql = "SELECT t.chat_user, COALESCE(u.role,'BIDDER') as role, " +
                     "MAX(t.sent_at) as last_time, " +
                     "(SELECT m.message FROM chat_messages m " +
                     " WHERE (m.sender_username=t.chat_user AND m.receiver_username='ADMIN') " +
                     "    OR (m.sender_username='ADMIN' AND m.receiver_username=t.chat_user) " +
                     " ORDER BY m.sent_at DESC LIMIT 1) as last_msg " +
                     "FROM (SELECT CASE WHEN sender_username='ADMIN' THEN receiver_username " +
                     "                  ELSE sender_username END as chat_user, sent_at " +
                     "      FROM chat_messages) t " +
                     "LEFT JOIN users u ON u.username = t.chat_user " +
                     "GROUP BY t.chat_user, u.role ORDER BY last_time DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                String username = rs.getString("chat_user");
                String role     = rs.getString("role");
                String lastMsg  = rs.getString("last_msg");
                if (lastMsg == null) lastMsg = "";
                // Truncate last message for preview
                lastMsg = lastMsg.replace("|","~").replace(";",",");
                if (lastMsg.length() > 30) lastMsg = lastMsg.substring(0, 27) + "...";
                sb.append(username).append("|")
                  .append(role).append("|")
                  .append(lastMsg).append(";");
            }
        } catch (Exception e) { e.printStackTrace(); }
        return sb.toString();
    }
}
