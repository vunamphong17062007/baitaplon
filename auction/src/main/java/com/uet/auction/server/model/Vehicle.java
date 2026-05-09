package com.uet.auction.server.model;

import java.sql.Timestamp;

public class Vehicle extends Product {
    private String engineType; // Ví dụ: Xăng, Điện, Hybrid
    private int mileage;       // Số km đã đi

    public Vehicle(String name, long startPrice, Timestamp endTime, String sellerUsername, String engineType, int mileage) {
        // Gọi Constructor của lớp cha (Product) với category là "VEHICLE"
        super(name, startPrice, endTime, sellerUsername, "VEHICLE"); 
        this.engineType = engineType;
        this.mileage = mileage;
    }

    @Override
    public String getSpecificDetails() {
        // Ghép các thuộc tính riêng thành 1 chuỗi để lát nữa ném xuống Database
        return engineType + "|" + mileage;
    }

    // Getters
    public String getEngineType() { return engineType; }
    public int getMileage() { return mileage; }
}