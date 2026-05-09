package com.uet.auction.server.model;

import java.sql.Timestamp;

public class Electronics extends Product {
    private String brand;         // Ví dụ: Apple, Samsung, Sony
    private int warrantyMonths;   // Số tháng bảo hành

    public Electronics(String name, long startPrice, Timestamp endTime, String sellerUsername, String brand, int warrantyMonths) {
        super(name, startPrice, endTime, sellerUsername, "ELECTRONICS");
        this.brand = brand;
        this.warrantyMonths = warrantyMonths;
    }

    @Override
    public String getSpecificDetails() {
        return brand + "|" + warrantyMonths;
    }

    public String getBrand() { return brand; }
    public int getWarrantyMonths() { return warrantyMonths; }
}