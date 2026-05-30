package com.uet.auction.server.util;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.DriverManager;

public class DatabaseConnection {

    private static final String URL  = "jdbc:mysql://localhost:3306/biddingxxx_db?serverTimezone=Asia/Ho_Chi_Minh&useSSL=false&allowPublicKeyRetrieval=true";
    private static final String USER = "root";
    private static final String PASS = "1234567890";

    private static HikariDataSource dataSource;

    static {
        try {
            HikariConfig config = new HikariConfig();
            config.setJdbcUrl(URL);
            config.setUsername(USER);
            config.setPassword(PASS);
            config.setDriverClassName("com.mysql.cj.jdbc.Driver");
            config.setMaximumPoolSize(50);
            config.setMinimumIdle(5);
            config.setConnectionTimeout(10_000);
            config.setIdleTimeout(600_000);
            config.setKeepaliveTime(30_000);
            config.setPoolName("BiddingXXX-Pool");
            dataSource = new HikariDataSource(config);
            System.out.println("=== HIKARI POOL: sẵn sàng (tối đa 50 connections) ===");
        } catch (Exception e) {
            System.out.println("⚠ HikariCP không khởi tạo được: " + e.getMessage());
            System.out.println("⚠ Chuyển về chế độ kết nối trực tiếp (không có pool).");
            dataSource = null;
        }
    }

    public static Connection getConnection() {
        // Dùng pool nếu sẵn sàng, fallback về DriverManager nếu không
        if (dataSource != null) {
            try {
                return dataSource.getConnection();
            } catch (Exception e) {
                System.out.println("❌ Lỗi pool: " + e.getMessage());
            }
        }
        // Fallback: kết nối trực tiếp như cũ
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            return DriverManager.getConnection(URL, USER, PASS);
        } catch (Exception e) {
            System.out.println("❌ Lỗi kết nối MySQL: " + e.getMessage());
            return null;
        }
    }
}
