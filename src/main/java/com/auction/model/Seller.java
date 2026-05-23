package com.auction.model;

import com.auction.model.enums.UserRole;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Seller extends User {
    private double rating;
    private final List<Auction> createdAuctions = new ArrayList<>();

    public Seller(long id, String username, String email, String passwordHash,
                  LocalDateTime createdAt, Address address, double rating) {
        super(id, username, email, passwordHash, createdAt, address);
        this.rating = rating;
    }

    public Seller() {}

    @Override
    public UserRole getRole() { return UserRole.SELLER; }

    public double getRating() { return rating; }
    public void setRating(double rating) { this.rating = rating; }

    public List<Auction> getCreatedAuctions() { return createdAuctions; }

    @Override
    public String prettyPrint() {
        return String.format("[Seller #%d] %s | Email: %s | Rating: %.1f",
                id, username, email, rating);
    }
}
