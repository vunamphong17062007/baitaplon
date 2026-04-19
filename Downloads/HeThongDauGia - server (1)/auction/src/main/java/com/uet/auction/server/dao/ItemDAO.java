package com.uet.auction.server.dao;

import com.uet.auction.server.util.DatabaseConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class ItemDAO {
    
    // 1. Thêm sản phẩm
    public String addItem(String name, long price, int durationHours, String seller, String imageName) {
        String sql = "INSERT INTO products (name, start_price, current_price, end_time, seller_username, image_path, highest_bidder) " +
                     "VALUES (?, ?, ?, DATE_ADD(NOW(), INTERVAL ? HOUR), ?, ?, 'CHƯA CÓ')";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, name);
            stmt.setLong(2, price);
            stmt.setLong(3, price);
            stmt.setInt(4, durationHours);
            stmt.setString(5, seller);
            stmt.setString(6, imageName);
            if (stmt.executeUpdate() > 0) return "SUCCESS;Đăng sản phẩm thành công!";
            else return "FAIL;Không thể lưu sản phẩm vào cơ sở dữ liệu.";
        } catch (Exception e) {
            e.printStackTrace();
            return "FAIL;Lỗi hệ thống Server: " + e.getMessage();
        }
    }

    // 2. Lấy danh sách sản phẩm CỦA TÔI
    public String getMyItems(String username) {
        StringBuilder result = new StringBuilder();
        String sql = "SELECT id, name, start_price, current_price, highest_bidder FROM products WHERE seller_username = ? ORDER BY id DESC";        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    // Chú ý: Trả về dấu , và ; cho đồng bộ với Client thay vì | và # như cũ
                    result.append(rs.getInt("id")).append(",")
                          .append(rs.getString("name")).append(",")
                          .append(rs.getLong("start_price")).append(",")
                          .append(rs.getLong("current_price")).append(",")
                          .append(rs.getString("highest_bidder")).append(";");
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
        return result.toString();
    }

    // 3. Lấy TOÀN BỘ sản phẩm đang đấu giá (Trang chủ)
    public String getAllActiveItems() {
        StringBuilder sb = new StringBuilder();
        String sql = "SELECT id, name, current_price, end_time, image_path FROM products WHERE end_time > NOW() ORDER BY end_time ASC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                sb.append(rs.getInt("id")).append(",")
                  .append(rs.getString("name")).append(",")
                  .append(rs.getLong("current_price")).append(",")
                  .append(rs.getTimestamp("end_time").toString()).append(",")
                  .append(rs.getString("image_path")).append(";");
            }
        } catch (Exception e) { e.printStackTrace(); }
        return sb.toString();
    }

    // 4. Xóa sản phẩm
    public boolean deleteProduct(int productId) {
        String sql = "DELETE FROM products WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, productId);
            return stmt.executeUpdate() > 0;
        } catch (Exception e) { e.printStackTrace(); return false; }
    }

    // 5. Cập nhật ảnh
    public boolean updateImage(int productId, String path) {
        String sql = "UPDATE products SET image_path = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, path);
            stmt.setInt(2, productId);
            return stmt.executeUpdate() > 0;
        } catch (Exception e) { e.printStackTrace(); return false; }
    }

    // 6. Hàm xử lý Đặt giá
    // 6. Hàm xử lý Đặt giá (Có tích hợp Tạm giữ & Hoàn tiền ví)
    public String placeBid(int productId, long bidAmount, String bidder) {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            // TẮT CHẾ ĐỘ TỰ ĐỘNG LƯU: Bắt đầu một Giao dịch (Transaction)
            conn.setAutoCommit(false); 

            // 1. Kiểm tra sản phẩm và lấy thông tin người giữ top 1 cũ
            // Thêm "FOR UPDATE" để khóa dòng này lại, không cho ai giành giật lúc đang xử lý tiền
            String checkSql = "SELECT current_price, seller_username, highest_bidder FROM products WHERE id = ? FOR UPDATE";
            long currentPrice = 0;
            String seller = "";
            String prevBidder = "";

            try (PreparedStatement checkStmt = conn.prepareStatement(checkSql)) {
                checkStmt.setInt(1, productId);
                try (ResultSet rs = checkStmt.executeQuery()) {
                    if (rs.next()) {
                        currentPrice = rs.getLong("current_price");
                        seller = rs.getString("seller_username");
                        prevBidder = rs.getString("highest_bidder");
                    } else {
                        return "FAIL;Sản phẩm không tồn tại!";
                    }
                }
            }

            // Kiểm tra luật đấu giá cơ bản
            if (seller.equals(bidder)) return "FAIL;Bạn không thể tự đặt giá cho sản phẩm của mình!";
            if (bidAmount <= currentPrice) return "FAIL;Mức giá phải lớn hơn giá hiện tại (" + currentPrice + "đ)";

            // 2. Kiểm tra số dư của người mua mới
            String checkBalanceSql = "SELECT balance FROM users WHERE username = ? FOR UPDATE";
            long bidderBalance = 0;
            try (PreparedStatement balStmt = conn.prepareStatement(checkBalanceSql)) {
                balStmt.setString(1, bidder);
                try (ResultSet rs = balStmt.executeQuery()) {
                    if (rs.next()) bidderBalance = rs.getLong("balance");
                    else return "FAIL;Không tìm thấy tài khoản ví!";
                }
            }

            if (bidderBalance < bidAmount) {
                return "FAIL;Số dư không đủ (" + bidderBalance + "đ)! Vui lòng nạp thêm tiền.";
            }

            // 3. Trừ tiền người mua mới (Tạm giữ)
            String deductSql = "UPDATE users SET balance = balance - ? WHERE username = ?";
            try (PreparedStatement deductStmt = conn.prepareStatement(deductSql)) {
                deductStmt.setLong(1, bidAmount);
                deductStmt.setString(2, bidder);
                deductStmt.executeUpdate();
            }

            // 4. Hoàn tiền cho người mua cũ (Nếu trước đó đã có người đặt)
            // Giá cũ (currentPrice) chính là số tiền mà người cũ đã bị tạm giữ
            if (prevBidder != null && !prevBidder.equals("CHƯA CÓ") && !prevBidder.isEmpty()) {
                String refundSql = "UPDATE users SET balance = balance + ? WHERE username = ?";
                try (PreparedStatement refundStmt = conn.prepareStatement(refundSql)) {
                    refundStmt.setLong(1, currentPrice);
                    refundStmt.setString(2, prevBidder);
                    refundStmt.executeUpdate();
                }
            }

            // 5. Cập nhật giá mới và người giữ top 1 vào bảng products
            String updateProductSql = "UPDATE products SET current_price = ?, highest_bidder = ? WHERE id = ?";
            try (PreparedStatement updateStmt = conn.prepareStatement(updateProductSql)) {
                updateStmt.setLong(1, bidAmount);
                updateStmt.setString(2, bidder);
                updateStmt.setInt(3, productId);
                updateStmt.executeUpdate();
            }

            // XÁC NHẬN THÀNH CÔNG: Lưu vĩnh viễn toàn bộ thay đổi vào Database
            conn.commit(); 
            return "SUCCESS;Đặt giá thành công! Hệ thống đã tạm giữ " + bidAmount + "đ từ ví của bạn.";

        } catch (Exception e) {
            // NẾU CÓ BẤT KỲ LỖI NÀO: Hủy bỏ toàn bộ quá trình, tiền không bị mất
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
            }
            e.printStackTrace();
            return "FAIL;Lỗi xử lý giao dịch cơ sở dữ liệu!";
        } finally {
            // Mở khóa Giao dịch, trả hệ thống về bình thường
            if (conn != null) {
                try { 
                    conn.setAutoCommit(true); 
                    conn.close(); 
                } catch (SQLException ex) { ex.printStackTrace(); }
            }
        }
    }
}