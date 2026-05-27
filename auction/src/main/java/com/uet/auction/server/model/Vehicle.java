package com.uet.auction.server.model;

import java.sql.Timestamp;

public class Vehicle extends Product {
    private String engineType;
    private int mileage;

    public Vehicle(String name, long startPrice, Timestamp endTime, String sellerUsername, String engineType, int mileage) {

        super(name, startPrice, endTime, sellerUsername, "VEHICLE");
        this.engineType = engineType;
        this.mileage = mileage;
    }

    @Override
    public String getSpecificDetails() {

        return engineType + "|" + mileage;
    }

    public String getEngineType() { return engineType; }
    public int getMileage() { return mileage; }
}
