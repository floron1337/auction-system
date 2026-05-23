package com.auction.model;

import com.auction.interfaces.Auditable;
import com.auction.interfaces.Identifiable;
import com.auction.interfaces.Printable;
import java.time.LocalDateTime;
import java.util.Objects;

public class Review implements Identifiable<Long>, Printable, Auditable {
    private long id;
    private long auctionId;
    private long reviewerId;
    private long revieweeId;
    private int rating;
    private String comment;
    private LocalDateTime createdAt;

    public Review(long id, long auctionId, long reviewerId, long revieweeId,
                  int rating, String comment, LocalDateTime createdAt) {
        this.id = id;
        this.auctionId = auctionId;
        this.reviewerId = reviewerId;
        this.revieweeId = revieweeId;
        this.rating = rating;
        this.comment = comment;
        this.createdAt = createdAt;
    }

    public Review() {}

    @Override
    public Long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getAuctionId() { return auctionId; }
    public void setAuctionId(long auctionId) { this.auctionId = auctionId; }

    public long getReviewerId() { return reviewerId; }
    public void setReviewerId(long reviewerId) { this.reviewerId = reviewerId; }

    public long getRevieweeId() { return revieweeId; }
    public void setRevieweeId(long revieweeId) { this.revieweeId = revieweeId; }

    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    @Override
    public String prettyPrint() {
        return String.format("[Review #%d] Rating: %d/5 | %s | La: %s",
                id, rating, comment != null ? comment : "", createdAt);
    }

    @Override
    public String getAuditDescription() {
        return String.format("Review[#%d, auctionId=%d, rating=%d]", id, auctionId, rating);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Review r)) return false;
        return id == r.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
