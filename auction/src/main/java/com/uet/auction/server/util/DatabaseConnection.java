package com.uet.auction.server.util;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;

public class DatabaseConnection {

    private static final String URL  = "jdbc:mysql://localhost:3306/biddingxxx_db?serverTimezone=Asia/Ho_Chi_Minh&useSSL=false&allowPublicKeyRetrieval=true";
    private static final String USER = "root";
    private static final String PASS = "1234567890";

    private static final HikariDataSource dataSource;

    static {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(URL);
        config.setUsername(USER);
        config.setPassword(PASS);
        config.setDriverClassName("com.mysql.cj.jdbc.Driver");

        // Pool size: tối đa 50 connection dùng chung, tối thiểu 5 luôn sẵn
        config.setMaximumPoolSize(50);
        config.setMinimumIdle(5);

        // Timeout nếu chờ lấy connection quá lâu (10 giây)
        config.setConnectionTimeout(10_000);

        // Đóng connection không dùng sau 10 phút
        config.setIdleTimeout(600_000);

        // Tái kiểm tra connection mỗi 30 giây
        config.setKeepaliveTime(30_000);

        config.setPoolName("BiddingXXX-Pool");

        dataSource = new HikariDataSource(config);
        System.out.println("=== HIKARI CONNECTION POOL KHỞI ĐỘNG: tối đa 50 connections ===");
    }

    public static Connection getConnection() {
        try {
            return dataSource.getConnection();
        } catch (Exception e) {
            System.out.println("❌ Lỗi lấy connection từ pool: " + e.getMessage());
            return null;
        }
    }
}
