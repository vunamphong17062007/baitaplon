package com.uet.auction.server.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import com.uet.auction.server.model.Admin;
import com.uet.auction.server.model.Bidder;
import com.uet.auction.server.model.Seller;
import com.uet.auction.server.model.User;
import com.uet.auction.server.util.DatabaseConnection;
import com.uet.auction.server.util.PasswordUtil;

public class UserDAO {
    
    // 1. Kiểm tra đăng nhập (hỗ trợ tự động migration plaintext → hash)
    public User login(String username, String password) {
        String sql = "SELECT * FROM users WHERE username = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, username);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    String stored = rs.getString("password");
                    String role   = rs.getString("role");
                    int    id     = rs.getInt("id");
                    String user   = rs.getString("username");

                    boolean match;
                    if (PasswordUtil.isHashed(stored)) {
                        // Mật khẩu đã được hash — so sánh an toàn
                        match = PasswordUtil.verify(password, stored);
                    } else {
                        // Mật khẩu plaintext (người dùng cũ) — so sánh trực tiếp
                        match = password.equals(stored);
                        if (match) {
                            // Tự động nâng cấp lên hash ngay lần đăng nhập này
                            upgradePlaintextPassword(username, password, conn);
                            System.out.println("🔐 Đã nâng cấp mật khẩu plaintext → hash cho: " + username);
                        }
                    }

                    if (!match) return null;
                    if (role.equals("ADMIN"))  return new Admin(id, user, PasswordUtil.hash(password));
                    if (role.equals("SELLER")) return new Seller(id, user, PasswordUtil.hash(password));
                    if (role.equals("BIDDER")) return new Bidder(id, user, PasswordUtil.hash(password));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    private void upgradePlaintextPassword(String username, String plaintext, Connection conn) {
        String sql = "UPDATE users SET password = ? WHERE username = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, PasswordUtil.hash(plaintext));
            stmt.setString(2, username);
            stmt.executeUpdate();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // 2. Đăng ký
    public boolean register(String username, String password, String role) {
        String checkSql = "SELECT id FROM users WHERE username = ?";
        String insertSql = "INSERT INTO users (username, password, email, role) VALUES (?, ?, ?, ?)";        
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement checkStmt = conn.prepareStatement(checkSql)) {
            
            checkStmt.setString(1, username);
            try (ResultSet rs = checkStmt.executeQuery()) {
                if (rs.next()) return false; // Đã tồn tại
            }
            
            try (PreparedStatement insertStmt = conn.prepareStatement(insertSql)) {
                insertStmt.setString(1, username);
                insertStmt.setString(2, PasswordUtil.hash(password)); // Lưu hash, không lưu plaintext
                insertStmt.setString(3, username);
                insertStmt.setString(4, role);
                return insertStmt.executeUpdate() > 0;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    // 3. Lấy Role
    public String getUserRole(String username) {
        String sql = "SELECT role FROM users WHERE username = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, username);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return rs.getString("role");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return "UNKNOWN";
    }

    // 4. Lấy tất cả người dùng
    public String getAllUsers() {
        StringBuilder sb = new StringBuilder();
        // Lấy thông tin user + Đơn Nạp + Đơn Rút
        String sql = "SELECT u.id, u.username, u.email, u.role, u.balance, " +
                     "COALESCE(d.amount, 0) as dep_amount, COALESCE(d.id, 0) as dep_id, " +
                     "COALESCE(w.amount, 0) as wit_amount, COALESCE(w.id, 0) as wit_id " +
                     "FROM users u " +
                     "LEFT JOIN deposit_requests d ON u.username = d.username AND d.status = 'PENDING' " +
                     "LEFT JOIN withdraw_requests w ON u.username = w.username AND w.status = 'PENDING' " +
                     "ORDER BY u.id DESC"; 
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                // Trả về 9 cột dữ liệu
                sb.append(rs.getInt("id")).append(",")
                  .append(rs.getString("username")).append(",")
                  .append(rs.getString("email")).append(",")
                  .append(rs.getString("role")).append(",")
                  .append(rs.getLong("balance")).append(",")
                  .append(rs.getLong("dep_amount")).append(",") 
                  .append(rs.getInt("dep_id")).append(",")
                  .append(rs.getLong("wit_amount")).append(",") 
                  .append(rs.getInt("wit_id")).append(";");
            }
        } catch (Exception e) { e.printStackTrace(); }
        return sb.toString();
    }

    // 5. Xóa người dùng
    // 5. Xóa người dùng (Đã nâng cấp: Kiểm tra ràng buộc dữ liệu)
    public boolean deleteUser(String username) {
        // 🛡️ BƯỚC 1: Kiểm tra xem User có đang tham gia phiên đấu giá ACTIVE nào không
        // (Bao gồm cả việc đang là Người bán hoặc đang là Top Bidder)
        String checkSql = "SELECT id FROM products WHERE status = 'ACTIVE' AND (seller_username = ? OR highest_bidder = ?) LIMIT 1";
        
        // 🛡️ BƯỚC 2: Câu lệnh xóa nếu an toàn
        String deleteSql = "DELETE FROM users WHERE username = ?";
        
        try (Connection conn = DatabaseConnection.getConnection()) {
            
            // Chạy kiểm tra ràng buộc trước
            try (PreparedStatement checkStmt = conn.prepareStatement(checkSql)) {
                checkStmt.setString(1, username);
                checkStmt.setString(2, username);
                try (ResultSet rs = checkStmt.executeQuery()) {
                    if (rs.next()) {
                        System.out.println("🚨 Từ chối xóa: Tài khoản " + username + " đang có giao dịch chưa hoàn tất!");
                        return false; // Trả về false để ServerMain báo FAIL cho Admin
                    }
                }
            }
            
            // Nếu không vướng bận gì, tiến hành xóa
            try (PreparedStatement deleteStmt = conn.prepareStatement(deleteSql)) {
                deleteStmt.setString(1, username);
                return deleteStmt.executeUpdate() > 0;
            }
            
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
    // 1. Lấy số dư hiện tại của tài khoản
    public long getBalance(String username) {
        String sql = "SELECT balance FROM users WHERE username = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return rs.getLong("balance");
            }
        } catch (Exception e) { e.printStackTrace(); }
        return 0;
    }
    // 2. Bidder gửi yêu cầu nạp tiền
    public boolean requestDeposit(String username, long amount) {
        if (amount <= 0) {
            System.out.println("🚨 CẢNH BÁO BẢO MẬT: Tài khoản " + username + " đang cố tình nạp số tiền âm!");
            return false; 
        }
        String sql = "INSERT INTO deposit_requests (username, amount) VALUES (?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            stmt.setLong(2, amount);
            return stmt.executeUpdate() > 0;
        } catch (Exception e) { e.printStackTrace(); return false; }
    }

    // 3. Admin lấy danh sách các đơn đang chờ duyệt (PENDING)
    public String getPendingDeposits() {
        StringBuilder sb = new StringBuilder();
        String sql = "SELECT id, username, amount FROM deposit_requests WHERE status = 'PENDING'";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                sb.append(rs.getInt("id")).append(",")
                  .append(rs.getString("username")).append(",")
                  .append(rs.getLong("amount")).append(";");
            }
        } catch (Exception e) { e.printStackTrace(); }
        return sb.toString();
    }

    // 4. Admin Bấm Duyệt hoặc Từ chối
    public boolean processDeposit(int requestId, boolean isApproved) {
        String updateReqSql = "UPDATE deposit_requests SET status = ? WHERE id = ?";
        String getReqSql = "SELECT username, amount FROM deposit_requests WHERE id = ?";
        String updateUserSql = "UPDATE users SET balance = balance + ? WHERE username = ?";

        try (Connection conn = DatabaseConnection.getConnection()) {
            // Đổi trạng thái đơn thành APPROVED hoặc REJECTED
            try (PreparedStatement stmt1 = conn.prepareStatement(updateReqSql)) {
                stmt1.setString(1, isApproved ? "APPROVED" : "REJECTED");
                stmt1.setInt(2, requestId);
                stmt1.executeUpdate();
            }

            // Nếu Admin bấm DUYỆT (APPROVED), tiến hành cộng tiền
            if (isApproved) {
                String user = ""; long amt = 0;
                try (PreparedStatement stmt2 = conn.prepareStatement(getReqSql)) {
                    stmt2.setInt(1, requestId);
                    try (ResultSet rs = stmt2.executeQuery()) {
                        if (rs.next()) {
                            user = rs.getString("username");
                            amt = rs.getLong("amount");
                        }
                    }
                }
                if (!user.isEmpty() && amt > 0) {
                    try (PreparedStatement stmt3 = conn.prepareStatement(updateUserSql)) {
                        stmt3.setLong(1, amt);
                        stmt3.setString(2, user);
                        stmt3.executeUpdate();
                    }
                }
            }
            return true;
        } catch (Exception e) { e.printStackTrace(); return false; }
    }
    // --- 1. HÀM XIN RÚT TIỀN (Có cơ chế tạm khóa tiền) ---
    public String requestWithdraw(String username, long amount) {
        if (amount <= 0) {
            System.out.println("🚨 CẢNH BÁO BẢO MẬT: Tài khoản " + username + " đang cố tình rút số tiền âm!");
            return "FAIL;Số tiền không hợp lệ! Vui lòng không hack hệ thống!";
        }
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false); // Bật Transaction
            
            // A. Kiểm tra số dư hiện tại (FOR UPDATE để khóa dòng)
            long currentBalance = 0;
            String checkSql = "SELECT balance FROM users WHERE username = ? FOR UPDATE";
            try(PreparedStatement stmt = conn.prepareStatement(checkSql)) {
                stmt.setString(1, username);
                try(ResultSet rs = stmt.executeQuery()) {
                    if(rs.next()) currentBalance = rs.getLong("balance");
                    else return "FAIL;Không tìm thấy tài khoản!";
                }
            }
            
            if (currentBalance < amount) return "FAIL;Số dư không đủ để rút!";
            
            // B. Trừ tiền (Tạm khóa)
            String deductSql = "UPDATE users SET balance = balance - ? WHERE username = ?";
            try(PreparedStatement stmt = conn.prepareStatement(deductSql)) {
                stmt.setLong(1, amount);
                stmt.setString(2, username);
                stmt.executeUpdate();
            }
            
            // C. Tạo đơn rút tiền
            String insertSql = "INSERT INTO withdraw_requests (username, amount) VALUES (?, ?)";
            try(PreparedStatement stmt = conn.prepareStatement(insertSql)) {
                stmt.setString(1, username);
                stmt.setLong(2, amount);
                stmt.executeUpdate();
            }
            
            conn.commit(); // Lưu vĩnh viễn
            return "SUCCESS;Đã gửi yêu cầu rút tiền! Số tiền tạm thời bị trừ khỏi ví.";
        } catch(Exception e) {
            if(conn!=null) try{conn.rollback();}catch(Exception ex){}
            return "FAIL;Lỗi hệ thống khi xử lý!";
        } finally {
            if(conn!=null) try{conn.setAutoCommit(true); conn.close();}catch(Exception ex){}
        }
    }

    // --- 2. ADMIN DUYỆT / TỪ CHỐI RÚT TIỀN ---
    public boolean processWithdraw(int requestId, boolean isApproved) {
        String updateReq = "UPDATE withdraw_requests SET status = ? WHERE id = ?";
        String getReq = "SELECT username, amount FROM withdraw_requests WHERE id = ?";
        String refundSql = "UPDATE users SET balance = balance + ? WHERE username = ?";

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);

            // A. Cập nhật trạng thái đơn
            try (PreparedStatement stmt = conn.prepareStatement(updateReq)) {
                stmt.setString(1, isApproved ? "APPROVED" : "REJECTED");
                stmt.setInt(2, requestId);
                stmt.executeUpdate();
            }

            // B. NẾU TỪ CHỐI -> Cộng hoàn trả tiền lại cho User
            if (!isApproved) {
                String user = ""; long amt = 0;
                try (PreparedStatement stmt = conn.prepareStatement(getReq)) {
                    stmt.setInt(1, requestId);
                    ResultSet rs = stmt.executeQuery();
                    if(rs.next()) { user = rs.getString("username"); amt = rs.getLong("amount"); }
                }
                if(!user.isEmpty() && amt > 0) {
                    try (PreparedStatement stmt = conn.prepareStatement(refundSql)) {
                        stmt.setLong(1, amt);
                        stmt.setString(2, user);
                        stmt.executeUpdate();
                    }
                }
            }
            conn.commit();
            return true;
        } catch(Exception e) { return false; }
    }
    public long getSystemRevenue() {
        String sql = "SELECT balance FROM users WHERE role = 'ADMIN' LIMIT 1";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            if (rs.next()) return rs.getLong("balance");
        } catch (Exception e) { e.printStackTrace(); }
        return 0;
    }

    public void settleExpiredAuctions() {
        String findExpiredSql = "SELECT id, current_price, seller_username, highest_bidder " +
                                "FROM products WHERE end_time <= NOW() AND status = 'ACTIVE'";
        
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false); // Bắt đầu giao dịch tài chính
            
            try (PreparedStatement stmt = conn.prepareStatement(findExpiredSql);
                 ResultSet rs = stmt.executeQuery()) {
                
                while (rs.next()) {
                    int productId = rs.getInt("id");
                    long finalPrice = rs.getLong("current_price");
                    String seller = rs.getString("seller_username");
                    String winner = rs.getString("highest_bidder");

                    if (winner != null && !winner.equals("CHƯA CÓ")) {
                        // 1. TÍNH TOÁN HOA HỒNG 1% cho hệ thống
                        long adminFee = (long) (finalPrice * 0.01);
                        long sellerNet = finalPrice - adminFee;

                        // 2. CỘNG 99% CHO SELLER
                        String updateSellerSql = "UPDATE users SET balance = balance + ? WHERE username = ?";
                        try (PreparedStatement ps = conn.prepareStatement(updateSellerSql)) {
                            ps.setLong(1, sellerNet);
                            ps.setString(2, seller);
                            ps.executeUpdate();
                        }

                        // 3. CỘNG 1% VÀO DOANH THU HỆ THỐNG (balance của ADMIN)
                        String updateAdminSql = "UPDATE users SET balance = balance + ? WHERE role = 'ADMIN' LIMIT 1";
                        try (PreparedStatement ps = conn.prepareStatement(updateAdminSql)) {
                            ps.setLong(1, adminFee);
                            ps.executeUpdate();
                        }

                        System.out.println("✅ THANH TOÁN: Phiên #" + productId + " kết thúc. Seller nhận: " + sellerNet + " (99%), Hệ thống thu: " + adminFee + " (1%)");
                    }

                    // 4. ĐÁNH DẤU SẢN PHẨM ĐÃ XỬ LÝ XONG
                    String markDoneSql = "UPDATE products SET status = 'COMPLETED' WHERE id = ?";
                    try (PreparedStatement ps = conn.prepareStatement(markDoneSql)) {
                        ps.setInt(1, productId);
                        ps.executeUpdate();
                    }
                }
            }
            conn.commit(); // Hoàn tất toàn bộ luồng tiền
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}