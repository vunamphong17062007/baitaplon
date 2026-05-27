package com.uet.auction.server.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public class PasswordUtil {

    private static final String PEPPER = "BIDDINGXXX_SECURE_2024";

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

    public static boolean verify(String inputPassword, String storedHash) {
        return hash(inputPassword).equals(storedHash);
    }

    public static boolean isHashed(String password) {
        return password != null && password.length() == 64
                && password.matches("[a-f0-9]+");
    }
}
