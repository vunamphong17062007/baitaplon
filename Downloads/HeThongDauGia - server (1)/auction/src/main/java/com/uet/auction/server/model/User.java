package com.uet.auction.server.model;

public class User {
    private int id;
    private String username;
    private String password;
    private String role; // Vai trò: "BIDDER", "SELLER", hoặc "ADMIN"

    public User(int id, String username, String password, String role) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.role = role;
    }

    // Các hàm Getters để lấy thông tin
    public int getId() { return id; }
    public String getUsername() { return username; }
    public String getPassword() { return password; }
    public String getRole() { return role; }
}