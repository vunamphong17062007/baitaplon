package com.uet.auction.server.model;

public class Bidder extends User {
    public Bidder(int id, String username, String password) {
        super(id, username, password, "BIDDER");
    }

    @Override
    public String getPermissions() {
        return "NGƯỜI MUA: Xem sản phẩm, Đặt giá, Nạp tiền";
    }
}
