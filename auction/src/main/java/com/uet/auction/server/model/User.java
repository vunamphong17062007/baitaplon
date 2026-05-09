package com.uet.auction.server.model;

public abstract class User {
    protected int id;
    protected String username;
    protected String password;
    protected String role;

    public User(int id, String username, String password, String role) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.role = role;
    }

    // Hàm trừu tượng: Ép các loại người dùng phải định nghĩa quyền hạn của mình
    public abstract String getPermissions();

    // Getters chung cho mọi loại User
    public int getId() { return id; }
    public String getUsername() { return username; }
    public String getPassword() { return password; }
    public String getRole() { return role; }
}