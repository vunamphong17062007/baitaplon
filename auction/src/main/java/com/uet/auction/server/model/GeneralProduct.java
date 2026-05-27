package com.uet.auction.server.model;

import java.sql.Timestamp;

public class GeneralProduct extends Product {
    private String description;
    private String condition;

    public GeneralProduct(String name, long startPrice, Timestamp endTime, String sellerUsername,
                          String description, String condition) {
        super(name, startPrice, endTime, sellerUsername, "GENERAL");
        this.description = description;
        this.condition = condition;
    }

    @Override
    public String getSpecificDetails() {
        return description + "|" + condition;
    }

    public String getDescription() { return description; }
    public String getCondition() { return condition; }
}
