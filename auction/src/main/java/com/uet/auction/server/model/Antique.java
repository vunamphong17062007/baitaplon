package com.uet.auction.server.model;

import java.sql.Timestamp;

public class Antique extends Product {
    private String era;
    private String material;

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
