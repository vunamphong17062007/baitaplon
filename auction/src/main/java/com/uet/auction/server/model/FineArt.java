package com.uet.auction.server.model;

import java.sql.Timestamp;

public class FineArt extends Product {
    private String artist;       // Tên nghệ sĩ/họa sĩ
    private int creationYear;    // Năm sáng tác

    public FineArt(String name, long startPrice, Timestamp endTime, String sellerUsername, String artist, int creationYear) {
        super(name, startPrice, endTime, sellerUsername, "ART");
        this.artist = artist;
        this.creationYear = creationYear;
    }

    @Override
    public String getSpecificDetails() {
        return artist + "|" + creationYear;
    }

    public String getArtist() { return artist; }
    public int getCreationYear() { return creationYear; }
}