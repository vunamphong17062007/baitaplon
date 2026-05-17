package com.uet.auction.server.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Tiện ích hash mật khẩu bằng SHA-256 + pepper cố định.
 * Tốt hơn nhiều so với lưu plaintext, nhưng vẫn cần nâng cấp
 * lên BCrypt nếu triển khai production thực sự.
 */
public class PasswordUtil {

    private static final String PEPPER = "BIDDINGXXX_SECURE_2024";

    /**
     * Hash mật khẩu: SHA-256(PEPPER + password) → chuỗi hex 64 ký tự.
     */
    public static String hash(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = (PEPPER + password).getBytes(StandardCharsets.UTF_8);
            byte[] digest = md.digest(bytes);
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException("Lỗi hash mật khẩu", e);
        }
    }

    /**
     * Kiểm tra một mật khẩu có khớp với hash đã lưu không.
     */
    public static boolean verify(String inputPassword, String storedHash) {
        return hash(inputPassword).equals(storedHash);
    }

    /**
     * Phân biệt hash (64 ký tự hex) với plaintext để hỗ trợ migration.
     */
    public static boolean isHashed(String password) {
        return password != null && password.length() == 64
                && password.matches("[a-f0-9]+");
    }
}
