package com.uet.auction.server.dao;

import com.uet.auction.server.util.DatabaseConnection;
import com.uet.auction.server.util.PasswordUtil;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.Assumptions;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration test cho logic đặt giá (placeBid).
 * Kiểm tra các quy tắc tài chính quan trọng nhất của hệ thống.
 * Yêu cầu: MySQL đang chạy với DB biddingxxx_db.
 */
@DisplayName("ProductDAO.placeBid() – Logic đặt giá & hoàn tiền (Integration Test)")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class PlaceBidLogicTest {

    private static ProductDAO productDAO;

    // Tài khoản test
    private static final String BIDDER_A   = "junit_bidder_a";
    private static final String BIDDER_B   = "junit_bidder_b";
    private static final String TEST_SELLER = "junit_seller_bid";
    private static final long   BALANCE_A  = 1_000_000L;
    private static final long   BALANCE_B  = 2_000_000L;

    // Sản phẩm test (id được gán sau khi INSERT)
    private static int testProductId = -1;

    @BeforeAll
    static void setup() throws Exception {
        // Kiểm tra kết nối DB – nếu không được thì bỏ qua toàn bộ test
        Connection probe = DatabaseConnection.getConnection();
        Assumptions.assumeTrue(probe != null,
                "SKIPPED: Không kết nối được MySQL – chạy test này từ IntelliJ khi server DB hoạt động");
        probe.close();

        productDAO = new ProductDAO();
        cleanupTestData();

        try (Connection conn = DatabaseConnection.getConnection()) {
            // Tạo seller test
            insertUser(conn, TEST_SELLER, "SELLER", 0L);
            // Tạo 2 bidder test với số dư ban đầu
            insertUser(conn, BIDDER_A, "BIDDER", BALANCE_A);
            insertUser(conn, BIDDER_B, "BIDDER", BALANCE_B);

            // Tạo sản phẩm test, kết thúc sau 2 giờ
            Timestamp endTime = Timestamp.from(Instant.now().plus(2, ChronoUnit.HOURS));
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO products (name, category, start_price, current_price, end_time, " +
                    "seller_username, highest_bidder, status, specific_details) " +
                    "VALUES (?,?,?,?,?,?,?,?,?)",
                    PreparedStatement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, "Sản phẩm JUnit Test");
                ps.setString(2, "GENERAL");
                ps.setLong(3, 100_000L);
                ps.setLong(4, 100_000L);
                ps.setTimestamp(5, endTime);
                ps.setString(6, TEST_SELLER);
                ps.setString(7, "CHƯA CÓ");
                ps.setString(8, "ACTIVE");
                ps.setString(9, "Mô tả test|Mới");
                ps.executeUpdate();
                ResultSet rs = ps.getGeneratedKeys();
                if (rs.next()) testProductId = rs.getInt(1);
            }
        }
    }

    @AfterAll
    static void teardown() throws Exception {
        cleanupTestData();
    }

    private static void cleanupTestData() throws Exception {
        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) return;   // DB không khả dụng – không có gì để dọn
        try (conn) {
            if (testProductId > 0) {
                exec(conn, "DELETE FROM bid_history WHERE product_id = ?", testProductId);
                exec(conn, "DELETE FROM products WHERE id = ?", testProductId);
            }
            // Xóa theo tên sản phẩm để đề phòng id chưa được gán
            exec(conn, "DELETE FROM bid_history WHERE product_id IN " +
                    "(SELECT id FROM products WHERE name = 'Sản phẩm JUnit Test')");
            exec(conn, "DELETE FROM products WHERE name = 'Sản phẩm JUnit Test'");
            exec(conn, "DELETE FROM users WHERE username IN (?,?,?)",
                    BIDDER_A, BIDDER_B, TEST_SELLER);
        }
    }

    private static void exec(Connection conn, String sql, Object... params) {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                if (params[i] instanceof Integer) ps.setInt(i + 1, (Integer) params[i]);
                else if (params[i] instanceof Long)    ps.setLong(i + 1, (Long) params[i]);
                else                                   ps.setString(i + 1, (String) params[i]);
            }
            ps.executeUpdate();
        } catch (Exception ignored) {}
    }

    private static void insertUser(Connection conn, String username, String role, long balance)
            throws Exception {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO users (username, password, role, balance, email) VALUES (?,?,?,?,?)")) {
            ps.setString(1, username);
            ps.setString(2, PasswordUtil.hash("test1234"));
            ps.setString(3, role);
            ps.setLong(4, balance);
            ps.setString(5, username + "@test.com");
            ps.executeUpdate();
        }
    }

    private long getBalance(String username) throws Exception {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT balance FROM users WHERE username = ?")) {
            ps.setString(1, username);
            ResultSet rs = ps.executeQuery();
            return rs.next() ? rs.getLong(1) : -1;
        }
    }

    private long getCurrentPrice() throws Exception {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT current_price FROM products WHERE id = ?")) {
            ps.setInt(1, testProductId);
            ResultSet rs = ps.executeQuery();
            return rs.next() ? rs.getLong(1) : -1;
        }
    }

    // ──────────────────────────────────────────
    // Test cases
    // ──────────────────────────────────────────

    @Test
    @Order(1)
    @DisplayName("Đặt giá hợp lệ (cao hơn giá hiện tại) → SUCCESS")
    void bidHigherThanCurrentSucceeds() {
        String result = productDAO.placeBid(testProductId, BIDDER_A, 200_000L);
        assertTrue(result.startsWith("SUCCESS"),
                "Bid hợp lệ phải trả về SUCCESS, nhận: " + result);
    }

    @Test
    @Order(2)
    @DisplayName("Đặt giá = giá hiện tại → FAIL")
    void bidEqualToCurrentFails() {
        // Giá hiện tại là 200_000 sau test trước
        String result = productDAO.placeBid(testProductId, BIDDER_B, 200_000L);
        assertTrue(result.startsWith("FAIL"),
                "Bid bằng giá hiện tại phải FAIL, nhận: " + result);
    }

    @Test
    @Order(3)
    @DisplayName("Đặt giá thấp hơn giá hiện tại → FAIL")
    void bidLowerThanCurrentFails() {
        String result = productDAO.placeBid(testProductId, BIDDER_B, 150_000L);
        assertTrue(result.startsWith("FAIL"),
                "Bid thấp hơn giá hiện tại phải FAIL, nhận: " + result);
    }

    @Test
    @Order(4)
    @DisplayName("Bidder A bid lại (tự tăng giá): chỉ trừ phần chênh lệch, không mất tiền cũ")
    void sameUserRebidDeductsOnlyDifference() throws Exception {
        // Sau Order(1): BIDDER_A đã bid 200_000, số dư = 1_000_000 - 200_000 = 800_000
        long balanceBefore = getBalance(BIDDER_A); // 800_000

        // BIDDER_A tự tăng lên 300_000 (chênh lệch = 100_000)
        String result = productDAO.placeBid(testProductId, BIDDER_A, 300_000L);
        assertTrue(result.startsWith("SUCCESS"), "Self-rebid phải SUCCESS: " + result);

        long balanceAfter = getBalance(BIDDER_A);
        long deducted = balanceBefore - balanceAfter;

        // Chỉ bị trừ phần chênh lệch: 300_000 - 200_000 = 100_000
        assertEquals(100_000L, deducted,
                "Self-rebid chỉ được trừ phần chênh lệch (100K), không phải toàn bộ giá mới (300K)");
    }

    @Test
    @Order(5)
    @DisplayName("Bidder B thắng: Bidder A được hoàn toàn bộ tiền đang giữ")
    void higherBidByOtherUserRefundsPreviousBidder() throws Exception {
        // Sau Order(4): BIDDER_A đang giữ 300_000, BIDDER_B chưa bid
        long balanceA_before = getBalance(BIDDER_A);
        long currentPrice    = getCurrentPrice(); // = 300_000

        // BIDDER_B bid 500_000 (cao hơn 300_000)
        String result = productDAO.placeBid(testProductId, BIDDER_B, 500_000L);
        assertTrue(result.startsWith("SUCCESS"), "BIDDER_B bid cao hơn phải SUCCESS: " + result);

        long balanceA_after = getBalance(BIDDER_A);

        // BIDDER_A phải được hoàn lại đúng currentPrice (300_000)
        assertEquals(currentPrice, balanceA_after - balanceA_before,
                "BIDDER_A phải được hoàn lại đúng " + currentPrice + " VNĐ");
    }

    @Test
    @Order(6)
    @DisplayName("Bidder A bid 2 lần, Bidder B thắng: A được hoàn giá cao nhất (không mất tiền bid lần 1)")
    void doubleRebidThenOutbidRefundsCorrectAmount() throws Exception {
        // Reset: tạo product mới để test độc lập
        int pid;
        try (Connection conn = DatabaseConnection.getConnection()) {
            // Reset số dư
            exec(conn, "UPDATE users SET balance = ? WHERE username = ?", BALANCE_A, BIDDER_A);
            exec(conn, "UPDATE users SET balance = ? WHERE username = ?", BALANCE_B, BIDDER_B);

            Timestamp endTime = Timestamp.from(Instant.now().plus(2, ChronoUnit.HOURS));
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO products (name,category,start_price,current_price,end_time," +
                    "seller_username,highest_bidder,status,specific_details) VALUES(?,?,?,?,?,?,?,?,?)",
                    PreparedStatement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, "Sản phẩm JUnit Test"); // trùng tên để cleanup dọn luôn
                ps.setString(2, "GENERAL");
                ps.setLong(3, 50_000L);
                ps.setLong(4, 50_000L);
                ps.setTimestamp(5, endTime);
                ps.setString(6, TEST_SELLER);
                ps.setString(7, "CHƯA CÓ");
                ps.setString(8, "ACTIVE");
                ps.setString(9, "Mô tả|Mới");
                ps.executeUpdate();
                ResultSet rs = ps.getGeneratedKeys();
                pid = rs.next() ? rs.getInt(1) : -1;
            }
        }
        assertTrue(pid > 0, "Phải tạo được sản phẩm test phụ");

        // Bước 1: A bid 100_000 → số dư A = 900_000
        productDAO.placeBid(pid, BIDDER_A, 100_000L);
        // Bước 2: A bid tiếp 200_000 → chỉ trừ thêm 100_000 → số dư A = 800_000
        productDAO.placeBid(pid, BIDDER_A, 200_000L);

        long balanceA_afterRebid = getBalance(BIDDER_A);
        assertEquals(800_000L, balanceA_afterRebid,
                "Sau 2 lần tự bid (100K→200K), số dư A phải là 800K (chỉ mất 200K giữ cọc)");

        // Bước 3: B bid 400_000 → A phải được hoàn 200_000
        productDAO.placeBid(pid, BIDDER_B, 400_000L);
        long balanceA_final = getBalance(BIDDER_A);

        assertEquals(BALANCE_A, balanceA_final,
                "Sau khi B thắng, A phải được hoàn đủ 200K → số dư về 1_000_000 ban đầu");
    }

    @Test
    @Order(7)
    @DisplayName("Bid với số dư không đủ → FAIL, số dư không thay đổi")
    void bidWithInsufficientBalanceFails() throws Exception {
        // Tạo user với số dư rất thấp
        String poorBidder = "junit_poor_bidder";
        try (Connection conn = DatabaseConnection.getConnection()) {
            exec(conn, "DELETE FROM users WHERE username = ?", poorBidder);
            insertUser(conn, poorBidder, "BIDDER", 10_000L);  // chỉ có 10K
        }

        try {
            String result = productDAO.placeBid(testProductId, poorBidder, 999_999L);
            assertTrue(result.startsWith("FAIL"),
                    "Bid vượt số dư phải FAIL: " + result);

            // Số dư phải không thay đổi
            long balance = getBalance(poorBidder);
            assertEquals(10_000L, balance, "Số dư không được thay đổi khi bid thất bại");
        } finally {
            try (Connection conn = DatabaseConnection.getConnection()) {
                exec(conn, "DELETE FROM users WHERE username = ?", poorBidder);
            }
        }
    }
}
