package com.uet.auction.server.dao;

import com.uet.auction.server.model.Product;
import com.uet.auction.server.util.DatabaseConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class ProductDAO {

    public String addProduct(Product product, int durationHours, String imageName) {
        String sql = "INSERT INTO products (name, start_price, current_price, end_time, seller_username, image_path, highest_bidder, category, specific_details, status) " +
                     "VALUES (?, ?, ?, DATE_ADD(NOW(), INTERVAL ? HOUR), ?, ?, 'CHƯA CÓ', ?, ?, 'PENDING')";

        try (Connection conn = DatabaseConnection.getConnection();

             PreparedStatement stmt = conn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, product.getName());
            stmt.setLong(2, product.getStartPrice());
            stmt.setLong(3, product.getStartPrice());
            stmt.setInt(4, durationHours);
            stmt.setString(5, product.getSellerUsername());
            stmt.setString(6, imageName);
            stmt.setString(7, product.getCategory());
            stmt.setString(8, product.getSpecificDetails());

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

            String selectProductSql = "SELECT current_price, highest_bidder, status FROM products WHERE id = ? FOR UPDATE";
            try (PreparedStatement stmtProd = conn.prepareStatement(selectProductSql)) {
                stmtProd.setInt(1, productId);
                try (ResultSet rsProd = stmtProd.executeQuery()) {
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

                    conn.commit();
                    result = "SUCCESS;Đặt giá thành công! Đã tạm giữ " + bidAmount + " VNĐ.";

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
                     "WHERE product_id = ? ORDER BY bid_time DESC LIMIT 20";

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
}
