package com.uet.auction.server.model;

import java.time.LocalDateTime;

public class Item {
    private int id;
    private String name;
    private String description;
    private long startingPrice;
    private long currentPrice;
    private LocalDateTime endTime;
    private String sellerUsername;
    private String status;
    private String imagePath;

    public Item(int id, String name, String description, long startingPrice, long currentPrice, LocalDateTime endTime, String sellerUsername, String status, String imagePath) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.startingPrice = startingPrice;
        this.currentPrice = currentPrice;
        this.endTime = endTime;
        this.sellerUsername = sellerUsername;
        this.status = status;
        this.imagePath = imagePath;
    }

    // --- GETTERS ---
    public int getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public long getStartingPrice() { return startingPrice; }
    public long getCurrentPrice() { return currentPrice; }
    public LocalDateTime getEndTime() { return endTime; }
    public String getSellerUsername() { return sellerUsername; }
    public String getStatus() { return status; }
    public String getImagePath() { return imagePath; }
}