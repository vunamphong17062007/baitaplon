package com.uet.auction.server.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {
    
    // Xóa bỏ biến "private static Connection connection;" đi
    
    private static final String URL = "jdbc:mysql://localhost:3306/auction_db";
    private static final String USER = "root";
    private static final String PASS = "123456"; // Nhớ đảm bảo pass này đúng với máy bạn nhé

    public static Connection getConnection() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            // MỖI LẦN GỌI SẼ MỞ 1 CÁNH CỬA MỚI HOÀN TOÀN TỚI MYSQL
            return DriverManager.getConnection(URL, USER, PASS);
            
        } catch (ClassNotFoundException | SQLException e) {
            System.out.println("❌ MySQL connection error!");
            e.printStackTrace();
            return null;
        }
    }
}