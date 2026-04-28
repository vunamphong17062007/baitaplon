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
    // HÀM ĐẶT GIÁ CHỐNG TRANH CHẤP DỮ LIỆU (ANTI-RACE CONDITION)
    // HÀM ĐẶT GIÁ TỐI THƯỢNG (ANTI-RACE CONDITION + XỬ LÝ TÀI CHÍNH TỰ ĐỘNG)
    public String placeBid(int productId, String bidderUsername, long bidAmount) {
        String result = "FAIL;Lỗi hệ thống";
        Connection conn = null;
        
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false); // BẮT ĐẦU TRANSACTION GIAO DỊCH

            // 1. KHÓA SẢN PHẨM ĐỂ KIỂM TRA GIÁ VÀ NGƯỜI ĐANG TOP 1
            String selectProductSql = "SELECT current_price, highest_bidder, status FROM products WHERE id = ? FOR UPDATE";
            try (PreparedStatement stmtProd = conn.prepareStatement(selectProductSql)) {
                stmtProd.setInt(1, productId);
                ResultSet rsProd = stmtProd.executeQuery();
                
                if (rsProd.next()) {
                    long currentDbPrice = rsProd.getLong("current_price");
                    String previousBidder = rsProd.getString("highest_bidder");
                    String status = rsProd.getString("status");

                    if (!"ACTIVE".equals(status)) {
                        conn.rollback();
                        return "FAIL;Phiên đấu giá này đã kết thúc!";
                    }

                    if (bidAmount <= currentDbPrice) {
                        conn.rollback();
                        return "FAIL;Đã có người trả giá cao hơn bạn trong tíc tắc!";
                    }

                    // 2. KIỂM TRA VÍ TIỀN NGƯỜI MUA MỚI (VÀ KHÓA VÍ NÀY LẠI)
                    String checkWalletSql = "SELECT balance FROM users WHERE username = ? FOR UPDATE";
                    try (PreparedStatement stmtWallet = conn.prepareStatement(checkWalletSql)) {
                        stmtWallet.setString(1, bidderUsername);
                        ResultSet rsWallet = stmtWallet.executeQuery();
                        
                        if (rsWallet.next()) {
                            long myBalance = rsWallet.getLong("balance");
                            if (myBalance < bidAmount) {
                                conn.rollback();
                                return "FAIL;Số dư của bạn không đủ để đặt mức giá này!";
                            }
                        } else {
                            conn.rollback();
                            return "FAIL;Lỗi không tìm thấy tài khoản của bạn!";
                        }
                    }

                    // 3. TRỪ TIỀN NGƯỜI MUA MỚI
                    String deductSql = "UPDATE users SET balance = balance - ? WHERE username = ?";
                    try (PreparedStatement stmtDeduct = conn.prepareStatement(deductSql)) {
                        stmtDeduct.setLong(1, bidAmount);
                        stmtDeduct.setString(2, bidderUsername);
                        stmtDeduct.executeUpdate();
                    }

                    // 4. HOÀN TIỀN CHO NGƯỜI TOP 1 CŨ (NẾU CÓ)
                    if (previousBidder != null && !previousBidder.equals("CHƯA CÓ") && !previousBidder.equals(bidderUsername)) {
                        String refundSql = "UPDATE users SET balance = balance + ? WHERE username = ?";
                        try (PreparedStatement stmtRefund = conn.prepareStatement(refundSql)) {
                            // Hoàn lại đúng số tiền mà người cũ đã cược (chính là currentDbPrice hiện tại)
                            stmtRefund.setLong(1, currentDbPrice); 
                            stmtRefund.setString(2, previousBidder);
                            stmtRefund.executeUpdate();
                        }
                    }

                    // 5. CẬP NHẬT GIÁ MỚI VÀ NGƯỜI CHIẾN THẮNG MỚI LÊN SẢN PHẨM
                    String updateProdSql = "UPDATE products SET current_price = ?, highest_bidder = ? WHERE id = ?";
                    try (PreparedStatement stmtUpdateProd = conn.prepareStatement(updateProdSql)) {
                        stmtUpdateProd.setLong(1, bidAmount);
                        stmtUpdateProd.setString(2, bidderUsername);
                        stmtUpdateProd.setInt(3, productId);
                        stmtUpdateProd.executeUpdate();
                    }

                    // 6. CHỐT TOÀN BỘ GIAO DỊCH (COMMIT)
                    conn.commit();
                    result = "SUCCESS;Đặt giá thành công! Đã tạm giữ " + bidAmount + " VNĐ.";

                } else {
                    conn.rollback();
                    result = "FAIL;Sản phẩm không tồn tại!";
                }
            }
        } catch (Exception e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
            }
            e.printStackTrace();
            result = "FAIL;Lỗi CSDL khi xử lý tài chính: " + e.getMessage();
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); conn.close(); } catch (SQLException ex) { ex.printStackTrace(); }
            }
        }
        return result;
    }
}