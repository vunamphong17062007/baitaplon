package com.uet.auction.server.dao;
import com.uet.auction.server.model.Product;


import com.uet.auction.server.util.DatabaseConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class ProductDAO { // Đã đổi tên class
    
    // 1. Thêm sản phẩm (Đã nâng cấp hỗ trợ đa hình - Polymorphism)
    public String addProduct(Product product, int durationHours, String imageName) {
        String sql = "INSERT INTO products (name, start_price, current_price, end_time, seller_username, image_path, highest_bidder, category, specific_details) " +
                     "VALUES (?, ?, ?, DATE_ADD(NOW(), INTERVAL ? HOUR), ?, ?, 'CHƯA CÓ', ?, ?)";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            // Lấy dữ liệu trực tiếp từ đối tượng Product
            // (Lưu ý: Bạn cần thêm các hàm Getter vào file Product.java nếu chưa có nhé)
            stmt.setString(1, product.getName());
            stmt.setLong(2, product.getStartPrice());
            stmt.setLong(3, product.getStartPrice());
            stmt.setInt(4, durationHours);
            stmt.setString(5, product.getSellerUsername());
            stmt.setString(6, imageName);
            stmt.setString(7, product.getCategory());
            
            // 🔥 ĐÂY LÀ SỨC MẠNH CỦA ĐA HÌNH (POLYMORPHISM)
            // DAO không cần biết đây là Xe hay Tranh, nó chỉ gọi hàm này, lớp con sẽ tự nhả dữ liệu đúng format!
            stmt.setString(8, product.getSpecificDetails());
            
            if (stmt.executeUpdate() > 0) return "SUCCESS;Đăng sản phẩm thành công!";
            else return "FAIL;Không thể lưu sản phẩm vào cơ sở dữ liệu.";
        } catch (Exception e) {
            e.printStackTrace();
            return "FAIL;Lỗi hệ thống Server: " + e.getMessage();
        }
    }
    /*
    Nếu thầy cô hỏi: "Tại sao em không tạo bảng vehicles riêng để lưu Động cơ và Số km, mà lại gộp 
    chung vào 1 cột String specific_details?"

    Bí kíp trả lời: "Dạ thưa thầy/cô, việc gộp chuỗi này là một dạng thiết kế Schema-less (Linh hoạt cấu trúc) 
    kết hợp với OOP. Nếu tạo bảng riêng, mỗi khi hệ thống có thêm 1 mặt hàng mới (VD: Bất động sản), em lại phải 
    can thiệp sửa cấu trúc CSDL và viết thêm hàng chục câu lệnh JOIN rất nặng máy. Với thiết kế này, dữ liệu dị 
    biệt được đóng gói bởi lớp Con (Vehicle, FineArt), Database chỉ làm nhiệm vụ lưu trữ. Khi load lên, Server 
    */

    // 2. Lấy danh sách sản phẩm CỦA TÔI
    public String getMyProducts(String username) {
        StringBuilder result = new StringBuilder();
        String sql = "SELECT id, name, start_price, current_price, highest_bidder FROM products WHERE seller_username = ? ORDER BY id DESC";        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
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
    public String getAllActiveProducts() {
        StringBuilder sb = new StringBuilder();
        String sql = "SELECT id, name, current_price, end_time, image_path, category, specific_details FROM products WHERE end_time > NOW() ORDER BY end_time ASC";       
         try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                sb.append(rs.getInt("id")).append(",")
                  .append(rs.getString("name")).append(",")
                  .append(rs.getLong("current_price")).append(",")
                  .append(rs.getTimestamp("end_time").toString()).append(",")
                  
                  // 🔴 ĐỔI DẤU ";" THÀNH DẤU "," Ở DÒNG NÀY
                  .append(rs.getString("image_path")).append(",") 
                  
                  .append(rs.getString("category")).append(",")
                  
                  // 🟢 DẤU ";" CHỈ ĐƯỢC ĐẶT Ở DÒNG CUỐI CÙNG NÀY
                  .append(rs.getString("specific_details")).append(";"); 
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

    // 6. Hàm xử lý Đặt giá (Giữ nguyên logic cực xịn của bạn)
    public String placeBid(int productId, long bidAmount, String bidder) {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false); 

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

            if (seller.equals(bidder)) return "FAIL;Bạn không thể tự đặt giá cho sản phẩm của mình!";
            if (bidAmount <= currentPrice) return "FAIL;Mức giá phải lớn hơn giá hiện tại (" + currentPrice + "đ)";
            
            String checkBalanceSql = "SELECT balance FROM users WHERE username = ? FOR UPDATE";
            long bidderBalance = 0;
            try (PreparedStatement balStmt = conn.prepareStatement(checkBalanceSql)) {
                balStmt.setString(1, bidder);
                try (ResultSet rs = balStmt.executeQuery()) {
                    if (rs.next()) bidderBalance = rs.getLong("balance");
                    else return "FAIL;Không tìm thấy tài khoản ví!";
                }
            }

            if (bidderBalance < bidAmount) return "FAIL;Số dư không đủ (" + bidderBalance + "đ)! Vui lòng nạp thêm tiền.";

            String deductSql = "UPDATE users SET balance = balance - ? WHERE username = ?";
            try (PreparedStatement deductStmt = conn.prepareStatement(deductSql)) {
                deductStmt.setLong(1, bidAmount);
                deductStmt.setString(2, bidder);
                deductStmt.executeUpdate();
            }

            if (prevBidder != null && !prevBidder.equals("CHƯA CÓ") && !prevBidder.isEmpty()) {
                String refundSql = "UPDATE users SET balance = balance + ? WHERE username = ?";
                try (PreparedStatement refundStmt = conn.prepareStatement(refundSql)) {
                    refundStmt.setLong(1, currentPrice);
                    refundStmt.setString(2, prevBidder);
                    refundStmt.executeUpdate();
                }
            }

            String updateProductSql = "UPDATE products SET current_price = ?, highest_bidder = ? WHERE id = ?";
            try (PreparedStatement updateStmt = conn.prepareStatement(updateProductSql)) {
                updateStmt.setLong(1, bidAmount);
                updateStmt.setString(2, bidder);
                updateStmt.setInt(3, productId);
                updateStmt.executeUpdate();
            }

            conn.commit(); 
            return "SUCCESS;Đặt giá thành công! Hệ thống đã tạm giữ " + bidAmount + "đ từ ví của bạn.";

        } catch (Exception e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
            }
            e.printStackTrace();
            return "FAIL;Lỗi xử lý giao dịch cơ sở dữ liệu!";
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); conn.close(); } catch (SQLException ex) { ex.printStackTrace(); }
            }
        }
    }
}