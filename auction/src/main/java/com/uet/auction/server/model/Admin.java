package com.uet.auction.server.model;

public class Admin extends User {
    public Admin(int id, String username, String password) {
        super(id, username, password, "ADMIN");
    }

    @Override
    public String getPermissions() {
        return "QUẢN TRỊ: Duyệt nạp/rút, Xóa người dùng, Quản lý sàn";
    }
}
