package com.uet.auction.server.model;

import java.sql.Timestamp;

public class FineArt extends Product {
    private String artist;
    private int creationYear;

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
