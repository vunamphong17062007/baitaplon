package com.uet.auction.server.model;

public class Seller extends User {
    public Seller(int id, String username, String password) {
        super(id, username, password, "SELLER");
    }

    @Override
    public String getPermissions() {
        return "NGƯỜI BÁN: Đăng sản phẩm, Quản lý kho hàng, Rút tiền";
    }
}
