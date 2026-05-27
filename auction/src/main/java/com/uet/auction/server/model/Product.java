package com.uet.auction.server.model;

import java.sql.Timestamp;

public abstract class Product {
    protected int id;
    protected String name;
    protected long startPrice;
    protected long currentPrice;
    protected Timestamp endTime;
    protected String sellerUsername;
    protected String highestBidder;
    protected String status;
    protected String category;

    public Product(String name, long startPrice, Timestamp endTime, String sellerUsername, String category) {
        this.name = name;
        this.startPrice = startPrice;
        this.currentPrice = startPrice;
        this.endTime = endTime;
        this.sellerUsername = sellerUsername;
        this.status = "ACTIVE";
        this.category = category;
    }

    public String getName() { return name; }
    public long getStartPrice() { return startPrice; }
    public String getSellerUsername() { return sellerUsername; }
    public String getCategory() { return category; }

    public abstract String getSpecificDetails();

}
