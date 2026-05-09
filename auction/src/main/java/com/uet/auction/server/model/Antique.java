package com.uet.auction.server.model;

import java.sql.Timestamp;

public class Antique extends Product {
    private String era;          // Ví dụ: Triều Nguyễn, Thế kỷ 18
    private String material;     // Gốm sứ, Đồng, Gỗ mun

    public Antique(String name, long startPrice, Timestamp endTime, String sellerUsername, String era, String material) {
        super(name, startPrice, endTime, sellerUsername, "ANTIQUE");
        this.era = era;
        this.material = material;
    }

    @Override
    public String getSpecificDetails() {
        return era + "|" + material;
    }

    public String getEra() { return era; }
    public String getMaterial() { return material; }
}