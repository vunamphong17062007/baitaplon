package com.uet.auction.server.dao;

import com.uet.auction.server.model.User;
import com.uet.auction.server.util.DatabaseConnection;
import com.uet.auction.server.util.PasswordUtil;
import org.junit.jupiter.api.*;

import java.sql.Connection;
import java.sql.PreparedStatement;

import org.junit.jupiter.api.Assumptions;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration test – yêu cầu MySQL đang chạy với DB biddingxxx_db.
 * Nếu DB không kết nối được, toàn bộ test sẽ tự động SKIPPED (không ERROR).
 */
@DisplayName("UserDAO – Xác thực người dùng (Integration Test)")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class UserAuthTest {

    private static UserDAO userDAO;
    private static final String TEST_USER    = "junit_test_user_auth";
    private static final String TEST_PASS    = "TestPass@2024";
    private static final String TEST_ROLE    = "BIDDER";
    private static final long   INIT_BALANCE = 500_000L;

    @BeforeAll
    static void setup() throws Exception {
        // Kiểm tra kết nối DB – nếu không được thì bỏ qua toàn bộ test
        Connection probe = DatabaseConnection.getConnection();
        Assumptions.assumeTrue(probe != null,
                "SKIPPED: Không kết nối được MySQL – chạy test này từ IntelliJ khi server DB hoạt động");
        probe.close();

        userDAO = new UserDAO();
        // Xóa user test cũ nếu còn sót lại từ lần chạy trước
        deleteTestUser();
        // Tạo user test với mật khẩu đã hash
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "INSERT INTO users (username, password, role, balance, email) VALUES (?,?,?,?,?)")) {
            ps.setString(1, TEST_USER);
            ps.setString(2, PasswordUtil.hash(TEST_PASS));
            ps.setString(3, TEST_ROLE);
            ps.setLong(4, INIT_BALANCE);
            ps.setString(5, TEST_USER + "@test.com");
            ps.executeUpdate();
        }
    }

    @AfterAll
    static void teardown() throws Exception {
        deleteTestUser();
    }

    private static void deleteTestUser() throws Exception {
        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) return;   // DB không khả dụng – không có gì để dọn
        try (conn; PreparedStatement ps = conn.prepareStatement("DELETE FROM users WHERE username = ?")) {
            ps.setString(1, TEST_USER);
            ps.executeUpdate();
        }
    }

    // ──────────────────────────────────────────
    // Đăng nhập
    // ──────────────────────────────────────────

    @Test
    @Order(1)
    @DisplayName("Đăng nhập thành công với tài khoản & mật khẩu đúng")
    void loginWithCorrectCredentialsReturnsUser() {
        User user = userDAO.login(TEST_USER, TEST_PASS);
        assertNotNull(user, "Đăng nhập đúng phải trả về đối tượng User");
        assertEquals(TEST_USER, user.getUsername());
        assertEquals(TEST_ROLE, user.getRole());
    }

    @Test
    @Order(2)
    @DisplayName("Đăng nhập thất bại khi mật khẩu sai")
    void loginWithWrongPasswordReturnsNull() {
        User user = userDAO.login(TEST_USER, "WrongPassword123");
        assertNull(user, "Mật khẩu sai phải trả về null");
    }

    @Test
    @Order(3)
    @DisplayName("Đăng nhập thất bại khi tài khoản không tồn tại")
    void loginWithNonExistentUserReturnsNull() {
        User user = userDAO.login("nonexistent_user_xyz", "anyPassword");
        assertNull(user, "Tài khoản không tồn tại phải trả về null");
    }

    @Test
    @Order(4)
    @DisplayName("Đăng nhập không ném exception dù username viết hoa")
    void loginWithUppercaseUsernameDoesNotThrow() {
        // Dù MySQL có case-sensitive hay không, hệ thống không được crash
        assertDoesNotThrow(() -> userDAO.login(TEST_USER.toUpperCase(), TEST_PASS));
    }

    @Test
    @Order(5)
    @DisplayName("Đăng nhập thất bại khi mật khẩu rỗng")
    void loginWithEmptyPasswordReturnsNull() {
        User user = userDAO.login(TEST_USER, "");
        assertNull(user, "Mật khẩu rỗng phải trả về null");
    }

    // ──────────────────────────────────────────
    // Số dư
    // ──────────────────────────────────────────

    @Test
    @Order(6)
    @DisplayName("Số dư ban đầu của user test đúng với giá trị khởi tạo")
    void initialBalanceIsCorrect() throws Exception {
        long balance;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT balance FROM users WHERE username = ?")) {
            ps.setString(1, TEST_USER);
            var rs = ps.executeQuery();
            assertTrue(rs.next(), "User test phải tồn tại");
            balance = rs.getLong("balance");
        }
        assertEquals(INIT_BALANCE, balance,
                "Số dư phải khớp với giá trị khởi tạo");
    }
}
