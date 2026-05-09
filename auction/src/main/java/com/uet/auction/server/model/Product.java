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
    protected String category; // Cực kỳ quan trọng để Server biết đây là loại hàng gì

    // Constructor chung cho mọi sản phẩm
    public Product(String name, long startPrice, Timestamp endTime, String sellerUsername, String category) {
        this.name = name;
        this.startPrice = startPrice;
        this.currentPrice = startPrice;
        this.endTime = endTime;
        this.sellerUsername = sellerUsername;
        this.status = "ACTIVE";
        this.category = category;
    }
    // Thêm các hàm Getter này để ProductDAO có thể lấy dữ liệu
    public String getName() { return name; }
    public long getStartPrice() { return startPrice; }
    public String getSellerUsername() { return sellerUsername; }
    public String getCategory() { return category; }
    
    // Abstract method: Ép các lớp con phải tự định nghĩa cách gom dữ liệu
    public abstract String getSpecificDetails(); 
    
    // Getters & Setters cho các thuộc tính chung...
}