package com.uet.auction.server.dao;

import com.uet.auction.server.model.Product;
import com.uet.auction.server.util.DatabaseConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.Collections;
import java.util.HashSet;

public class ProductDAO {

    // Chỉ 1 thread auto-bid chạy cho mỗi sản phẩm tại 1 thời điểm.
    private static final Set<Integer> autoBidLock =
            Collections.synchronizedSet(new HashSet<>());
    // Đánh dấu trigger mới đến trong khi lock đang bị giữ — thread hiện tại sẽ xử lý sau.
    private static final Set<Integer> autoBidPending =
            java.util.Collections.newSetFromMap(new java.util.concurrent.ConcurrentHashMap<>());

    /** Dữ liệu auto-bid của một người dùng trên một sản phẩm. */
    private static class AutoBidEntry {
        final String bidder;
        final long maxBid;
        final long increment;
        final long registeredAt; // Timestamp đăng ký — dùng làm tiebreaker khi maxBid bằng nhau
        AutoBidEntry(String bidder, long maxBid, long increment, long registeredAt) {
            this.bidder = bidder; this.maxBid = maxBid;
            this.increment = increment; this.registeredAt = registeredAt;
        }
    }

    public ProductDAO() {
        ensureAutoBidsTable();
        ensureProductsSchema();
    }

    /** Tạo bảng auto_bids nếu chưa có, và migrate cột created_at nếu thiếu. */
    private void ensureAutoBidsTable() {
        String createSql = "CREATE TABLE IF NOT EXISTS auto_bids (" +
                     "id INT AUTO_INCREMENT PRIMARY KEY," +
                     "product_id INT NOT NULL," +
                     "bidder_username VARCHAR(100) NOT NULL," +
                     "max_bid BIGINT NOT NULL," +
                     "increment_amount BIGINT NOT NULL," +
                     "is_active BOOLEAN DEFAULT TRUE," +
                     "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                     "UNIQUE KEY uk_auto_bid (product_id, bidder_username)" +
                     ")";
        try (Connection conn = DatabaseConnection.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(createSql)) { ps.executeUpdate(); }
            // Migration: thêm cột created_at nếu bảng cũ chưa có (tương thích MySQL 5.7+)
            String checkCol = "SELECT COUNT(*) FROM information_schema.COLUMNS " +
                              "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'auto_bids' " +
                              "AND COLUMN_NAME = 'created_at'";
            try (PreparedStatement ps = conn.prepareStatement(checkCol);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getInt(1) == 0) {
                    try (PreparedStatement add = conn.prepareStatement(
                            "ALTER TABLE auto_bids ADD COLUMN created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP")) {
                        add.executeUpdate();
                    }
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    /** Migration: thêm cột original_end_time vào products nếu chưa có (MySQL 5.7 compatible). */
    private void ensureProductsSchema() {
        String checkCol = "SELECT COUNT(*) FROM information_schema.COLUMNS " +
                          "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'products' " +
                          "AND COLUMN_NAME = 'original_end_time'";
        try (Connection conn = DatabaseConnection.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(checkCol);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getInt(1) == 0) {
                    try (PreparedStatement add = conn.prepareStatement(
                            "ALTER TABLE products ADD COLUMN original_end_time TIMESTAMP NULL")) {
                        add.executeUpdate();
                    }
                    // Backfill: gán original_end_time = end_time cho tất cả sản phẩm hiện có
                    try (PreparedStatement fill = conn.prepareStatement(
                            "UPDATE products SET original_end_time = end_time WHERE original_end_time IS NULL")) {
                        fill.executeUpdate();
                    }
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    public String addProduct(Product product, int durationHours, String imageName) {
        String sql = "INSERT INTO products (name, start_price, current_price, end_time, original_end_time, seller_username, image_path, highest_bidder, category, specific_details, status) " +
                     "VALUES (?, ?, ?, DATE_ADD(NOW(), INTERVAL ? HOUR), DATE_ADD(NOW(), INTERVAL ? HOUR), ?, ?, 'CHƯA CÓ', ?, ?, 'PENDING')";

        try (Connection conn = DatabaseConnection.getConnection();

             PreparedStatement stmt = conn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, product.getName());
            stmt.setLong(2, product.getStartPrice());
            stmt.setLong(3, product.getStartPrice());
            stmt.setInt(4, durationHours);  // end_time
            stmt.setInt(5, durationHours);  // original_end_time
            stmt.setString(6, product.getSellerUsername());
            stmt.setString(7, imageName);
            stmt.setString(8, product.getCategory());
            stmt.setString(9, product.getSpecificDetails());

            if (stmt.executeUpdate() > 0) {

                try (ResultSet rs = stmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        int newId = rs.getInt(1);
                        return "SUCCESS;" + newId;
                    }
                }
                return "SUCCESS;0";
            }
            else return "FAIL;Không thể lưu sản phẩm vào cơ sở dữ liệu.";
        } catch (Exception e) {
            e.printStackTrace();
            return "FAIL;Lỗi hệ thống Server: " + e.getMessage();
        }
    }

    public String getMyProducts(String username) {
        StringBuilder result = new StringBuilder();

        String sql = "SELECT id, name, start_price, current_price, highest_bidder, end_time, status FROM products WHERE seller_username = ? ORDER BY id DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {

                    long endTimeMs = 0;
                    if (rs.getTimestamp("end_time") != null) {
                        endTimeMs = rs.getTimestamp("end_time").getTime();
                    }

                    String status = rs.getString("status");
                    if (status == null) status = "ACTIVE";

                    result.append(rs.getInt("id")).append(",")
                          .append(rs.getString("name")).append(",")
                          .append(endTimeMs).append(",")
                          .append(rs.getLong("start_price")).append(",")
                          .append(rs.getLong("current_price")).append(",")
                          .append(rs.getString("highest_bidder")).append(",")
                          .append(status).append(";");
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
        return result.toString();
    }

    public String getPublicActivity(String targetUsername, String targetRole, String viewerRole) {
        StringBuilder sb = new StringBuilder();
        if (targetRole.equals("SELLER")) {

            String sql = "SELECT id, name, current_price, highest_bidder, end_time " +
                         "FROM products WHERE seller_username=? AND status='COMPLETED' " +
                         "ORDER BY end_time DESC LIMIT 7";
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, targetUsername);
                try (ResultSet rs = stmt.executeQuery()) {
                    java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("dd/MM/yyyy");
                    while (rs.next()) {
                        String winner = rs.getString("highest_bidder");
                        boolean sold = winner != null && !winner.equals("CHƯA CÓ");
                        sb.append(rs.getInt("id")).append("#")
                          .append(rs.getString("name")).append("#")
                          .append(rs.getLong("current_price")).append("#")
                          .append(sold ? winner : "Không có").append("#")
                          .append(rs.getTimestamp("end_time") != null
                                  ? sdf.format(rs.getTimestamp("end_time")) : "---")
                          .append(";");
                    }
                }
            } catch (Exception e) { e.printStackTrace(); }
        } else if (targetRole.equals("BIDDER")) {

            String sql = "SELECT p.id, p.name, p.highest_bidder, p.status, p.end_time " +
                         "FROM products p " +
                         "JOIN bid_history bh ON bh.product_id = p.id " +
                         "WHERE bh.bidder_username=? " +
                         "GROUP BY p.id ORDER BY p.end_time DESC LIMIT 20";
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, targetUsername);
                try (ResultSet rs = stmt.executeQuery()) {
                    java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("dd/MM/yyyy");
                    while (rs.next()) {
                        String winner = rs.getString("highest_bidder");
                        String status = rs.getString("status");
                        boolean won   = winner != null && winner.equals(targetUsername)
                                        && "COMPLETED".equals(status);
                        String result = "COMPLETED".equals(status) ? (won ? "THẮNG" : "THUA") : "ĐANG";
                        sb.append(rs.getInt("id")).append("#")
                          .append(rs.getString("name")).append("#")
                          .append(result).append("#")
                          .append(rs.getTimestamp("end_time") != null
                                  ? sdf.format(rs.getTimestamp("end_time")) : "---")
                          .append(";");
                    }
                }
            } catch (Exception e) { e.printStackTrace(); }
        }
        return sb.toString();
    }

    public String getPendingProducts() {
        StringBuilder sb = new StringBuilder();
        String sql = "SELECT id, name, category, start_price, seller_username, specific_details " +
                     "FROM products WHERE status = 'PENDING' ORDER BY id DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                String details = rs.getString("specific_details");
                if (details == null) details = "";
                sb.append(rs.getInt("id")).append("#")
                  .append(rs.getString("name")).append("#")
                  .append(rs.getString("category")).append("#")
                  .append(rs.getLong("start_price")).append("#")
                  .append(rs.getString("seller_username")).append("#")
                  .append(details).append(";");
            }
        } catch (Exception e) { e.printStackTrace(); }
        return sb.toString();
    }

    public boolean requestEndAuction(int productId, String seller) {
        String sql = "UPDATE products SET status = 'ENDING_REQUESTED' " +
                     "WHERE id = ? AND seller_username = ? AND status = 'ACTIVE'";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, productId);
            stmt.setString(2, seller);
            return stmt.executeUpdate() > 0;
        } catch (Exception e) { e.printStackTrace(); return false; }
    }

    public String getEndingRequestedProducts() {
        StringBuilder sb = new StringBuilder();
        String sql = "SELECT id, name, category, current_price, seller_username, highest_bidder " +
                     "FROM products WHERE status = 'ENDING_REQUESTED' ORDER BY id DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                String winner = rs.getString("highest_bidder");
                if (winner == null) winner = "CHƯA CÓ";
                sb.append(rs.getInt("id")).append("#")
                  .append(rs.getString("name")).append("#")
                  .append(rs.getString("category")).append("#")
                  .append(rs.getLong("current_price")).append("#")
                  .append(rs.getString("seller_username")).append("#")
                  .append(winner).append(";");
            }
        } catch (Exception e) { e.printStackTrace(); }
        return sb.toString();
    }

    public boolean approveEndAuction(int productId) {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            String selectSql = "SELECT current_price, seller_username, highest_bidder " +
                               "FROM products WHERE id = ? AND status = 'ENDING_REQUESTED' FOR UPDATE";
            long finalPrice = 0; String seller = null, winner = null;
            try (PreparedStatement stmt = conn.prepareStatement(selectSql)) {
                stmt.setInt(1, productId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (!rs.next()) { conn.rollback(); return false; }
                    finalPrice = rs.getLong("current_price");
                    seller     = rs.getString("seller_username");
                    winner     = rs.getString("highest_bidder");
                }
            }

            if (winner != null && !winner.equals("CHƯA CÓ") && finalPrice > 0) {
                long adminFee  = (long)(finalPrice * 0.01);
                long sellerNet = finalPrice - adminFee;
                try (PreparedStatement stmt = conn.prepareStatement(
                        "UPDATE users SET balance = balance + ? WHERE username = ?")) {
                    stmt.setLong(1, sellerNet); stmt.setString(2, seller); stmt.executeUpdate();
                }
                try (PreparedStatement stmt = conn.prepareStatement(
                        "UPDATE users SET balance = balance + ? WHERE role = 'ADMIN' LIMIT 1")) {
                    stmt.setLong(1, adminFee); stmt.executeUpdate();
                }
                System.out.println("✅ KẾT THÚC SỚM #" + productId + ": Seller +" + sellerNet + ", Admin +" + adminFee);
            }

            try (PreparedStatement stmt = conn.prepareStatement(
                    "UPDATE products SET status = 'COMPLETED', end_time = NOW() WHERE id = ?")) {
                stmt.setInt(1, productId); stmt.executeUpdate();
            }

            conn.commit();
            return true;
        } catch (Exception e) {
            if (conn != null) try { conn.rollback(); } catch (Exception ex) {}
            e.printStackTrace(); return false;
        } finally {
            if (conn != null) try { conn.setAutoCommit(true); conn.close(); } catch (Exception ex) {}
        }
    }

    public boolean rejectEndRequest(int productId) {
        String sql = "UPDATE products SET status = 'ACTIVE' WHERE id = ? AND status = 'ENDING_REQUESTED'";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, productId);
            return stmt.executeUpdate() > 0;
        } catch (Exception e) { e.printStackTrace(); return false; }
    }

    public boolean reviewProduct(int id, boolean approve) {
        String sql = approve
            ? "UPDATE products SET status = 'ACTIVE' WHERE id = ? AND status = 'PENDING'"
            : "DELETE FROM products WHERE id = ? AND status = 'PENDING'";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            return stmt.executeUpdate() > 0;
        } catch (Exception e) { e.printStackTrace(); return false; }
    }

    public String getAllActiveProducts() {
        StringBuilder sb = new StringBuilder();
        String sql = "SELECT id, name, current_price, end_time, image_path, category, specific_details, seller_username FROM products WHERE status = 'ACTIVE' AND end_time > NOW() ORDER BY end_time ASC";
         try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                String seller = rs.getString("seller_username");
                if (seller == null) seller = "";
                sb.append(rs.getInt("id")).append("#")
                  .append(rs.getString("name")).append("#")
                  .append(rs.getLong("current_price")).append("#")
                  .append(rs.getTimestamp("end_time") != null ? rs.getTimestamp("end_time").toString() : "").append("#")
                  .append(rs.getString("image_path")).append("#")
                  .append(rs.getString("category")).append("#")
                  .append(rs.getString("specific_details")).append("#")
                  .append(seller).append(";");
            }
        } catch (Exception e) { e.printStackTrace(); }
        return sb.toString();
    }

    public boolean deleteProduct(int productId) {
        String sqlFetch  = "SELECT current_price, highest_bidder FROM products WHERE id = ? FOR UPDATE";
        String sqlRefund = "UPDATE users SET balance = balance + ? WHERE username = ?";
        String sqlDelete = "DELETE FROM products WHERE id = ?";

        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            String topBidder = null;
            long currentPrice = 0;
            try (PreparedStatement stmt = conn.prepareStatement(sqlFetch)) {
                stmt.setInt(1, productId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (!rs.next()) {
                        conn.rollback();
                        System.out.println("⚠ Sản phẩm #" + productId + " không tồn tại.");
                        return false;
                    }
                    currentPrice = rs.getLong("current_price");
                    topBidder    = rs.getString("highest_bidder");
                }
            }

            if (topBidder != null && !topBidder.equals("CHƯA CÓ") && currentPrice > 0) {
                try (PreparedStatement stmt = conn.prepareStatement(sqlRefund)) {
                    stmt.setLong(1, currentPrice);
                    stmt.setString(2, topBidder);
                    stmt.executeUpdate();
                }
                System.out.println("💰 Hoàn " + currentPrice + " VNĐ cho " + topBidder);
            }

            try (PreparedStatement stmt = conn.prepareStatement(sqlDelete)) {
                stmt.setInt(1, productId);
                stmt.executeUpdate();
            }

            conn.commit();
            System.out.println("✔ Đã xóa sản phẩm #" + productId);
            return true;

        } catch (Exception e) {
            if (conn != null) try { conn.rollback(); } catch (Exception ex) { ex.printStackTrace(); }
            System.err.println("❌ Lỗi khi xóa sản phẩm #" + productId + ": " + e.getMessage());
            return false;
        } finally {
            if (conn != null) try { conn.setAutoCommit(true); conn.close(); } catch (Exception ex) { ex.printStackTrace(); }
        }
    }

    public boolean updateImage(int productId, String path) {
        String sql = "UPDATE products SET image_path = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, path);
            stmt.setInt(2, productId);
            return stmt.executeUpdate() > 0;
        } catch (Exception e) { e.printStackTrace(); return false; }
    }

    public String placeBid(int productId, String bidderUsername, long bidAmount) {
        String result = "FAIL;Lỗi hệ thống";
        Connection conn = null;

        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            String selectProductSql = "SELECT current_price, highest_bidder, status, end_time, original_end_time FROM products WHERE id = ? FOR UPDATE";
            try (PreparedStatement stmtProd = conn.prepareStatement(selectProductSql)) {
                stmtProd.setInt(1, productId);
                try (ResultSet rsProd = stmtProd.executeQuery()) {
                if (rsProd.next()) {
                    long currentDbPrice = rsProd.getLong("current_price");
                    String previousBidder = rsProd.getString("highest_bidder");
                    String status = rsProd.getString("status");
                    Timestamp endTime = rsProd.getTimestamp("end_time");
                    Timestamp originalEndTime = rsProd.getTimestamp("original_end_time");

                    if (!"ACTIVE".equals(status)) {
                        conn.rollback();
                        return "FAIL;Phiên đấu giá này đã kết thúc!";
                    }

                    if (bidAmount <= currentDbPrice) {
                        conn.rollback();
                        return "FAIL;Đã có người trả giá cao hơn bạn trong tíc tắc!";
                    }

                    // Nếu cùng user bid lại, họ sẽ được hoàn tiền bid cũ → chỉ cần đủ phần chênh lệch
                    boolean isSelfRebid = previousBidder != null
                            && !previousBidder.equals("CHƯA CÓ")
                            && previousBidder.equals(bidderUsername);
                    long requiredBalance = isSelfRebid ? (bidAmount - currentDbPrice) : bidAmount;

                    String checkWalletSql = "SELECT balance FROM users WHERE username = ? FOR UPDATE";
                    try (PreparedStatement stmtWallet = conn.prepareStatement(checkWalletSql)) {
                        stmtWallet.setString(1, bidderUsername);
                        try (ResultSet rsWallet = stmtWallet.executeQuery()) {
                        if (rsWallet.next()) {
                            long myBalance = rsWallet.getLong("balance");
                            if (myBalance < requiredBalance) {
                                conn.rollback();
                                return "FAIL;Số dư của bạn không đủ để đặt mức giá này!";
                            }
                        } else {
                            conn.rollback();
                            return "FAIL;Lỗi không tìm thấy tài khoản của bạn!";
                        }
                        }
                    }

                    String deductSql = "UPDATE users SET balance = balance - ? WHERE username = ?";
                    try (PreparedStatement stmtDeduct = conn.prepareStatement(deductSql)) {
                        stmtDeduct.setLong(1, bidAmount);
                        stmtDeduct.setString(2, bidderUsername);
                        stmtDeduct.executeUpdate();
                    }

                    if (previousBidder != null && !previousBidder.equals("CHƯA CÓ")) {
                        String refundSql = "UPDATE users SET balance = balance + ? WHERE username = ?";
                        try (PreparedStatement stmtRefund = conn.prepareStatement(refundSql)) {
                            stmtRefund.setLong(1, currentDbPrice);
                            stmtRefund.setString(2, previousBidder);
                            stmtRefund.executeUpdate();
                        }
                    }

                    String updateProdSql = "UPDATE products SET current_price = ?, highest_bidder = ? WHERE id = ?";
                    try (PreparedStatement stmtUpdateProd = conn.prepareStatement(updateProdSql)) {
                        stmtUpdateProd.setLong(1, bidAmount);
                        stmtUpdateProd.setString(2, bidderUsername);
                        stmtUpdateProd.setInt(3, productId);
                        stmtUpdateProd.executeUpdate();
                    }

                    String insertHistorySql = "INSERT INTO bid_history (product_id, bidder_username, bid_amount) VALUES (?, ?, ?)";
                    try (PreparedStatement stmtHistory = conn.prepareStatement(insertHistorySql)) {
                        stmtHistory.setInt(1, productId);
                        stmtHistory.setString(2, bidderUsername);
                        stmtHistory.setLong(3, bidAmount);
                        stmtHistory.executeUpdate();
                    }

                    // ── Anti-sniping: gia hạn 1 phút nếu bid trong 60 giây cuối ──
                    // Giới hạn: tổng gia hạn không vượt quá original_end_time + 1 giờ
                    boolean antiSnipingTriggered = false;
                    if (endTime != null) {
                        long secsLeft = (endTime.getTime() - System.currentTimeMillis()) / 1000;
                        if (secsLeft > 0 && secsLeft < 60) {
                            long baseTime = (originalEndTime != null) ? originalEndTime.getTime() : endTime.getTime();
                            long newEnd = endTime.getTime() + 60_000;
                            if (newEnd <= baseTime + 3_600_000) {
                                String extendSql = "UPDATE products SET end_time = ? WHERE id = ?";
                                try (PreparedStatement stmtExtend = conn.prepareStatement(extendSql)) {
                                    stmtExtend.setTimestamp(1, new Timestamp(newEnd));
                                    stmtExtend.setInt(2, productId);
                                    stmtExtend.executeUpdate();
                                }
                                antiSnipingTriggered = true;
                            }
                        }
                    }

                    conn.commit();
                    result = antiSnipingTriggered
                            ? "SUCCESS;Đặt giá thành công! Phiên được gia hạn thêm 1 phút (anti-sniping)."
                            : "SUCCESS;Đặt giá thành công! Đã tạm giữ " + bidAmount + " VNĐ.";

                    // ── Auto-bid: kích hoạt sau khi commit xong ──
                    final int pid = productId;
                    final long winPrice = bidAmount;
                    final String winner = bidderUsername;
                    new Thread(() -> triggerAutoBids(pid, winPrice, winner)).start();

                } else {
                    conn.rollback();
                    result = "FAIL;Sản phẩm không tồn tại!";
                }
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

    public String getProductDetail(int productId) {
        String sql = "SELECT id, name, category, specific_details, start_price, current_price, seller_username FROM products WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, productId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    String specificDetails = rs.getString("specific_details");
                    if (specificDetails == null) specificDetails = "";
                    String seller = rs.getString("seller_username");
                    if (seller == null) seller = "---";
                    return "SUCCESS;" + rs.getInt("id") + "#"
                            + rs.getString("name") + "#"
                            + rs.getString("category") + "#"
                            + specificDetails + "#"
                            + rs.getLong("start_price") + "#"
                            + rs.getLong("current_price") + "#"
                            + seller;
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
        return "FAIL;Không tìm thấy sản phẩm";
    }

    public String getBidHistory(int productId) {
        StringBuilder sb = new StringBuilder();
        String sql = "SELECT bidder_username, bid_amount, bid_time FROM bid_history " +
                     "WHERE product_id = ? ORDER BY bid_time DESC, bid_amount DESC LIMIT 20";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, productId);
            try (ResultSet rs = stmt.executeQuery()) {

                java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("HH:mm:ss dd/MM/yyyy");
                while (rs.next()) {
                    String name = rs.getString("bidder_username");
                    long price = rs.getLong("bid_amount");
                    String time = sdf.format(rs.getTimestamp("bid_time"));

                    sb.append(name).append(",").append(price).append(",").append(time).append(";");
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
        return sb.toString();
    }

    public String getSellerHistory(String username) {
        StringBuilder sb = new StringBuilder();
        String sql = "SELECT id, name, current_price, highest_bidder, end_time " +
                     "FROM products WHERE seller_username = ? AND status = 'COMPLETED' " +
                     "ORDER BY end_time DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            try (ResultSet rs = stmt.executeQuery()) {
                java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("HH:mm dd/MM/yyyy");
                while (rs.next()) {
                    String endTime = rs.getTimestamp("end_time") != null
                            ? sdf.format(rs.getTimestamp("end_time")) : "Chưa rõ";
                    String winner = rs.getString("highest_bidder");
                    if (winner == null || winner.equals("CHƯA CÓ")) winner = "Không có";

                    sb.append(rs.getInt("id")).append("#")
                      .append(rs.getString("name")).append("#")
                      .append(rs.getLong("current_price")).append("#")
                      .append(winner).append("#")
                      .append(endTime).append(";");
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
        return sb.toString();
    }

    public String getParticipatedAuctions(String username) {
        StringBuilder sb = new StringBuilder();

        String sql = "SELECT p.id, p.name, p.image_path, p.category, p.specific_details, p.start_price, " +
                     "p.end_time, p.highest_bidder, p.status, MAX(b.bid_amount) as my_highest_bid " +
                     "FROM products p " +
                     "JOIN bid_history b ON p.id = b.product_id " +
                     "WHERE b.bidder_username = ? " +
                     "GROUP BY p.id " +
                     "ORDER BY p.end_time DESC";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, username);
            try (ResultSet rs = stmt.executeQuery()) {
                java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("HH:mm dd/MM/yyyy");
                while (rs.next()) {
                    String endTime = "Chưa rõ";
                    if (rs.getTimestamp("end_time") != null) {
                        endTime = sdf.format(rs.getTimestamp("end_time"));
                    }

                    String status = rs.getString("status");
                    if (status == null) status = "ACTIVE";

                    sb.append(rs.getInt("id")).append("#")
                      .append(rs.getString("name")).append("#")
                      .append(rs.getString("image_path")).append("#")
                      .append(rs.getString("category")).append("#")
                      .append(rs.getString("specific_details")).append("#")
                      .append(rs.getLong("start_price")).append("#")
                      .append(endTime).append("#")
                      .append(rs.getLong("my_highest_bid")).append("#")
                      .append(rs.getString("highest_bidder")).append("#")
                      .append(status).append(";");
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
        return sb.toString();
    }

    // ════════════════════════════════════════════════════════════
    //  AUTO-BID
    // ════════════════════════════════════════════════════════════

    /**
     * Đặt hoặc cập nhật auto-bid cho người dùng trên một sản phẩm.
     * Kiểm tra số dư >= maxBid tại thời điểm đặt; trừ tiền thực tế khi auto-bid kích hoạt.
     */
    public String setAutoBid(int productId, String username, long maxBid, long increment) {
        if (maxBid <= 0 || increment <= 0)
            return "FAIL;maxBid và increment phải lớn hơn 0.";

        try (Connection conn = DatabaseConnection.getConnection()) {
            if (conn == null) return "FAIL;Lỗi kết nối CSDL.";
            conn.setAutoCommit(false);

            // Kiểm tra sản phẩm còn hoạt động
            String checkSql = "SELECT current_price, status FROM products WHERE id = ? FOR UPDATE";
            long currentPrice;
            try (PreparedStatement ps = conn.prepareStatement(checkSql)) {
                ps.setInt(1, productId);
                ResultSet rs = ps.executeQuery();
                if (!rs.next()) { conn.rollback(); return "FAIL;Sản phẩm không tồn tại."; }
                if (!"ACTIVE".equals(rs.getString("status"))) { conn.rollback(); return "FAIL;Phiên đã kết thúc."; }
                currentPrice = rs.getLong("current_price");
            }
            if (maxBid <= currentPrice) {
                conn.rollback();
                return "FAIL;maxBid phải cao hơn giá hiện tại (" + currentPrice + " VNĐ).";
            }

            // Kiểm tra số dư
            String balSql = "SELECT balance FROM users WHERE username = ? FOR UPDATE";
            try (PreparedStatement ps = conn.prepareStatement(balSql)) {
                ps.setString(1, username);
                ResultSet rs = ps.executeQuery();
                if (!rs.next()) { conn.rollback(); return "FAIL;Không tìm thấy tài khoản."; }
                if (rs.getLong("balance") < maxBid) {
                    conn.rollback();
                    return "FAIL;Số dư không đủ để đặt auto-bid (cần " + maxBid + " VNĐ cọc).";
                }
            }

            // Upsert vào auto_bids
            String upsertSql = "INSERT INTO auto_bids (product_id, bidder_username, max_bid, increment_amount, is_active) " +
                               "VALUES (?,?,?,?,TRUE) ON DUPLICATE KEY UPDATE max_bid=?, increment_amount=?, is_active=TRUE";
            try (PreparedStatement ps = conn.prepareStatement(upsertSql)) {
                ps.setInt(1, productId); ps.setString(2, username);
                ps.setLong(3, maxBid);   ps.setLong(4, increment);
                ps.setLong(5, maxBid);   ps.setLong(6, increment);
                ps.executeUpdate();
            }

            conn.commit();
            // Kích hoạt ngay nếu giá hiện tại cần outbid
            new Thread(() -> triggerAutoBids(productId, currentPrice, "")).start();
            return "SUCCESS;Đã đặt auto-bid! Hệ thống sẽ tự động đặt giá đến " + maxBid + " VNĐ.";
        } catch (Exception e) {
            e.printStackTrace();
            return "FAIL;Lỗi hệ thống: " + e.getMessage();
        }
    }

    /** Hủy auto-bid của người dùng. */
    public String cancelAutoBid(int productId, String username) {
        String sql = "UPDATE auto_bids SET is_active = FALSE WHERE product_id = ? AND bidder_username = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId); ps.setString(2, username);
            int rows = ps.executeUpdate();
            return rows > 0 ? "SUCCESS;Đã hủy auto-bid." : "FAIL;Không tìm thấy auto-bid.";
        } catch (Exception e) { return "FAIL;" + e.getMessage(); }
    }

    /** Trả về thông tin auto-bid hiện tại của user cho sản phẩm (hoặc NONE). */
    public String getAutoBid(int productId, String username) {
        String sql = "SELECT max_bid, increment_amount FROM auto_bids " +
                     "WHERE product_id = ? AND bidder_username = ? AND is_active = TRUE";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId); ps.setString(2, username);
            ResultSet rs = ps.executeQuery();
            if (rs.next())
                return "SUCCESS;" + rs.getLong("max_bid") + ";" + rs.getLong("increment_amount");
            return "SUCCESS;NONE";
        } catch (Exception e) { return "FAIL;" + e.getMessage(); }
    }

    /**
     * Kích hoạt auto-bid sau khi có lệnh bid thành công.
     * Dùng PriorityQueue (maxBid giảm dần) để chọn người auto-bid ưu tiên cao nhất.
     * Semaphore (autoBidLock) đảm bảo chỉ 1 luồng xử lý auto-bid cho mỗi sản phẩm.
     */
    private void triggerAutoBids(int productId, long ignoredPrice, String ignoredWinner) {
        autoBidPending.add(productId);
        if (!autoBidLock.add(productId)) return;
        try {
            while (autoBidPending.remove(productId)) {
                resolveAutoBids(productId);
            }
        } finally {
            autoBidLock.remove(productId);
            if (autoBidPending.contains(productId)) {
                new Thread(() -> triggerAutoBids(productId, 0, "")).start();
            }
        }
    }

    /**
     * Proxy Resolution (chuẩn eBay/Yahoo Auction): tính toán tức thì người thắng và giá thắng.
     *
     * Công thức: targetPrice = min(maxBid_winner, maxBid_runnerUp + increment_winner)
     *
     * Không có vòng lặp nhiều round — giải quyết trong MỘT bước duy nhất.
     * Người có maxBid thấp hơn bị loại ngay; người thắng trả giá đúng bằng (maxBid runner-up + 1 bước).
     */
    private boolean resolveAutoBids(int productId) {
        try (Connection conn = DatabaseConnection.getConnection()) {
            if (conn == null) return false;
            conn.setAutoCommit(false);

            // ── Đọc trạng thái sản phẩm ──────────────────────────────────────
            long latestPrice; String latestWinner; Timestamp endTime; Timestamp originalEndTime;
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT current_price, highest_bidder, status, end_time, original_end_time " +
                    "FROM products WHERE id = ? FOR UPDATE")) {
                ps.setInt(1, productId);
                ResultSet rs = ps.executeQuery();
                if (!rs.next() || !"ACTIVE".equals(rs.getString("status"))) { conn.rollback(); return false; }
                latestPrice     = rs.getLong("current_price");
                latestWinner    = rs.getString("highest_bidder");
                endTime         = rs.getTimestamp("end_time");
                originalEndTime = rs.getTimestamp("original_end_time");
            }

            // ── Lấy toàn bộ auto-bid đang active ──────────────────────────────
            List<AutoBidEntry> entries = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT bidder_username, max_bid, increment_amount, UNIX_TIMESTAMP(created_at) AS reg_ts " +
                    "FROM auto_bids WHERE product_id = ? AND is_active = TRUE")) {
                ps.setInt(1, productId);
                ResultSet rs = ps.executeQuery();
                while (rs.next())
                    entries.add(new AutoBidEntry(rs.getString("bidder_username"), rs.getLong("max_bid"),
                            rs.getLong("increment_amount"), rs.getLong("reg_ts")));
            }
            if (entries.isEmpty()) { conn.rollback(); return false; }

            // Sắp xếp: maxBid cao nhất trước; bằng nhau → đăng ký sớm hơn thắng
            entries.sort(Comparator.comparingLong((AutoBidEntry e) -> e.maxBid).reversed()
                                   .thenComparingLong(e -> e.registeredAt));

            // ── Tìm winner + vô hiệu hóa những ai không còn đủ điều kiện ─────
            AutoBidEntry winner = null;
            for (AutoBidEntry e : entries) {
                if (e.maxBid <= latestPrice) {
                    try (PreparedStatement ps = conn.prepareStatement(
                            "UPDATE auto_bids SET is_active = FALSE WHERE product_id = ? AND bidder_username = ?")) {
                        ps.setInt(1, productId); ps.setString(2, e.bidder); ps.executeUpdate();
                    }
                } else if (winner == null) {
                    winner = e;
                }
            }
            if (winner == null) { conn.commit(); return false; }

            // ── Tìm runner-up (viable và khác winner) ────────────────────────
            AutoBidEntry runnerUp = null;
            for (AutoBidEntry e : entries) {
                if (!e.bidder.equals(winner.bidder) && e.maxBid > latestPrice) {
                    runnerUp = e; break;
                }
            }

            // ── Tính targetPrice theo Proxy Resolution ────────────────────────
            long targetPrice = (runnerUp == null)
                    ? latestPrice + winner.increment
                    : runnerUp.maxBid + winner.increment;
            if (targetPrice > winner.maxBid) targetPrice = winner.maxBid;
            if (targetPrice <= latestPrice)  { conn.rollback(); return false; }

            // Nếu winner đang thắng và giá chưa cần tăng → không làm gì
            boolean isSelfRebid = winner.bidder.equals(latestWinner);
            if (isSelfRebid && latestPrice >= targetPrice) { conn.rollback(); return false; }

            // ── Kiểm tra số dư ────────────────────────────────────────────────
            long balance;
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT balance FROM users WHERE username = ? FOR UPDATE")) {
                ps.setString(1, winner.bidder);
                ResultSet rs = ps.executeQuery();
                if (!rs.next()) { conn.rollback(); return false; }
                balance = rs.getLong("balance");
            }
            long required = isSelfRebid ? (targetPrice - latestPrice) : targetPrice;
            if (balance < required) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE auto_bids SET is_active = FALSE WHERE product_id = ? AND bidder_username = ?")) {
                    ps.setInt(1, productId); ps.setString(2, winner.bidder); ps.executeUpdate();
                }
                conn.commit(); return false;
            }

            // ── Thực thi bid ──────────────────────────────────────────────────
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE users SET balance = balance - ? WHERE username = ?")) {
                ps.setLong(1, targetPrice); ps.setString(2, winner.bidder); ps.executeUpdate();
            }
            if (latestWinner != null && !latestWinner.equals("CHƯA CÓ")) {
                // Hoàn tiền người đang giữ (kể cả self-rebid: net = targetPrice − latestPrice)
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE users SET balance = balance + ? WHERE username = ?")) {
                    ps.setLong(1, latestPrice); ps.setString(2, latestWinner); ps.executeUpdate();
                }
            }

            // Safety net
            long maxEverBid;
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT COALESCE(MAX(bid_amount), 0) FROM bid_history WHERE product_id = ?")) {
                ps.setInt(1, productId);
                ResultSet rs = ps.executeQuery();
                maxEverBid = rs.next() ? rs.getLong(1) : 0;
            }
            if (targetPrice <= maxEverBid) { conn.rollback(); return false; }

            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE products SET current_price = ?, highest_bidder = ? WHERE id = ?")) {
                ps.setLong(1, targetPrice); ps.setString(2, winner.bidder); ps.setInt(3, productId);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO bid_history (product_id, bidder_username, bid_amount) VALUES (?,?,?)")) {
                ps.setInt(1, productId); ps.setString(2, winner.bidder); ps.setLong(3, targetPrice);
                ps.executeUpdate();
            }

            // ── Anti-sniping với giới hạn gia hạn tối đa 1 giờ ──────────────
            if (endTime != null) {
                long secsLeft = (endTime.getTime() - System.currentTimeMillis()) / 1000;
                if (secsLeft > 0 && secsLeft < 60) {
                    long baseTime  = (originalEndTime != null) ? originalEndTime.getTime() : endTime.getTime();
                    long newEndMs  = endTime.getTime() + 60_000;
                    if (newEndMs <= baseTime + 3_600_000) {
                        try (PreparedStatement ps = conn.prepareStatement(
                                "UPDATE products SET end_time = ? WHERE id = ?")) {
                            ps.setTimestamp(1, new Timestamp(newEndMs)); ps.setInt(2, productId); ps.executeUpdate();
                        }
                    }
                }
            }

            conn.commit();
            System.out.println("[PROXY-BID] " + winner.bidder + " → " + targetPrice + " VNĐ"
                    + (runnerUp != null ? " (runner-up: " + runnerUp.bidder + " maxBid=" + runnerUp.maxBid + ")" : "")
                    + " | SP#" + productId);
            return true;

        } catch (Exception e) { e.printStackTrace(); return false; }
    }
}
