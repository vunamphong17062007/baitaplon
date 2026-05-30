package com.uet.auction.server.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("PasswordUtil – Mã hóa & xác thực mật khẩu")
class PasswordUtilTest {

    // ──────────────────────────────────────────
    // hash()
    // ──────────────────────────────────────────

    @Test
    @DisplayName("Hash phải trả về chuỗi hex 64 ký tự (SHA-256)")
    void hashReturnsSHA256Length() {
        String result = PasswordUtil.hash("anyPassword");
        assertEquals(64, result.length(), "SHA-256 hex phải có đúng 64 ký tự");
    }

    @Test
    @DisplayName("Cùng mật khẩu → cùng hash (tính nhất quán)")
    void hashIsConsistentForSameInput() {
        String h1 = PasswordUtil.hash("secret123");
        String h2 = PasswordUtil.hash("secret123");
        assertEquals(h1, h2, "Hash của cùng mật khẩu phải luôn giống nhau");
    }

    @Test
    @DisplayName("Mật khẩu khác nhau → hash khác nhau")
    void hashDiffersForDifferentInputs() {
        String h1 = PasswordUtil.hash("password1");
        String h2 = PasswordUtil.hash("password2");
        assertNotEquals(h1, h2, "Mật khẩu khác nhau phải cho hash khác nhau");
    }

    @Test
    @DisplayName("Hash chỉ gồm ký tự hex hợp lệ (a-f, 0-9)")
    void hashContainsOnlyHexChars() {
        String hash = PasswordUtil.hash("testPassword");
        assertTrue(hash.matches("[a-f0-9]+"), "Hash phải chỉ chứa ký tự hex thường");
    }

    @Test
    @DisplayName("Pepper được áp dụng – hash khác với SHA-256 thuần túy của input")
    void hashIncludesPepper() throws Exception {
        String input = "myPassword";
        // Hash thuần SHA-256 KHÔNG có pepper
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] raw = md.digest(input.getBytes(StandardCharsets.UTF_8));
        StringBuilder rawHex = new StringBuilder();
        for (byte b : raw) rawHex.append(String.format("%02x", b));

        String withPepper = PasswordUtil.hash(input);
        assertNotEquals(rawHex.toString(), withPepper,
                "Hash với pepper phải khác SHA-256 thuần túy – pepper phải được áp dụng");
    }

    @Test
    @DisplayName("Hash chuỗi rỗng không ném exception")
    void hashEmptyStringDoesNotThrow() {
        assertDoesNotThrow(() -> PasswordUtil.hash(""),
                "Hash chuỗi rỗng phải hoạt động bình thường");
    }

    @Test
    @DisplayName("Hash chuỗi rỗng trả về 64 ký tự")
    void hashEmptyStringReturns64Chars() {
        assertEquals(64, PasswordUtil.hash("").length());
    }

    // ──────────────────────────────────────────
    // verify()
    // ──────────────────────────────────────────

    @Test
    @DisplayName("verify() trả về true khi mật khẩu đúng")
    void verifyCorrectPasswordReturnsTrue() {
        String password = "correctPassword";
        String hash = PasswordUtil.hash(password);
        assertTrue(PasswordUtil.verify(password, hash),
                "verify() phải trả về true với mật khẩu đúng");
    }

    @Test
    @DisplayName("verify() trả về false khi mật khẩu sai")
    void verifyWrongPasswordReturnsFalse() {
        String hash = PasswordUtil.hash("correctPassword");
        assertFalse(PasswordUtil.verify("wrongPassword", hash),
                "verify() phải trả về false với mật khẩu sai");
    }

    @Test
    @DisplayName("verify() phân biệt chữ hoa – chữ thường")
    void verifyCaseSensitive() {
        String hash = PasswordUtil.hash("Password");
        assertFalse(PasswordUtil.verify("password", hash),
                "verify() phải phân biệt chữ hoa/thường");
    }

    // ──────────────────────────────────────────
    // isHashed()
    // ──────────────────────────────────────────

    @Test
    @DisplayName("isHashed() trả về true với chuỗi hex 64 ký tự")
    void isHashedTrueFor64HexString() {
        String hash = PasswordUtil.hash("somePassword");
        assertTrue(PasswordUtil.isHashed(hash),
                "isHashed() phải nhận ra hash SHA-256 hợp lệ");
    }

    @Test
    @DisplayName("isHashed() trả về false với mật khẩu plaintext ngắn")
    void isHashedFalseForPlaintext() {
        assertFalse(PasswordUtil.isHashed("myplaintext"),
                "isHashed() phải trả về false với mật khẩu thường");
    }

    @Test
    @DisplayName("isHashed() trả về false với null")
    void isHashedFalseForNull() {
        assertFalse(PasswordUtil.isHashed(null),
                "isHashed() phải xử lý null an toàn");
    }

    @Test
    @DisplayName("isHashed() trả về false với chuỗi 64 ký tự nhưng có chữ hoa")
    void isHashedFalseForUppercaseHex() {
        // SHA-256 hex của hệ thống dùng chữ thường; chuỗi có chữ hoa → không phải hash của hệ thống
        String fakeHash = "A".repeat(64);
        assertFalse(PasswordUtil.isHashed(fakeHash),
                "isHashed() chỉ nhận hash hex chữ thường");
    }
}
