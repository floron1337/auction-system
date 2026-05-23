package com.auction.model;

import com.auction.interfaces.Auditable;
import com.auction.interfaces.Identifiable;
import com.auction.interfaces.Printable;
import com.auction.model.enums.AuctionStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public abstract class Auction implements Identifiable<Long>, Printable, Auditable {
    protected long id;
    protected Product product;
    protected Seller seller;
    protected BigDecimal startingPrice;
    protected LocalDateTime startTime;
    protected LocalDateTime endTime;
    protected AuctionStatus status;
    protected List<Bid> bids = new ArrayList<>();

    protected Auction(long id, Product product, Seller seller, BigDecimal startingPrice,
                      LocalDateTime startTime, LocalDateTime endTime, AuctionStatus status) {
        this.id = id;
        this.product = product;
        this.seller = seller;
        this.startingPrice = startingPrice;
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = status;
    }

    protected Auction() {}

    public abstract Bid placeBid(Bidder bidder, BigDecimal amount)
            throws com.auction.exception.InvalidBidException;
    public abstract Optional<Bidder> determineWinner();
    public abstract String getAuctionType();
    public abstract BigDecimal getCurrentPrice();

    @Override
    public Long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }

    public Seller getSeller() { return seller; }
    public void setSeller(Seller seller) { this.seller = seller; }

    public BigDecimal getStartingPrice() { return startingPrice; }
    public void setStartingPrice(BigDecimal startingPrice) { this.startingPrice = startingPrice; }

    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }

    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }

    public AuctionStatus getStatus() { return status; }
    public void setStatus(AuctionStatus status) { this.status = status; }

    public List<Bid> getBids() { return bids; }
    public void setBids(List<Bid> bids) { this.bids = bids; }

    @Override
    public String getAuditDescription() {
        return String.format("Auction[#%d, type=%s, status=%s]", id, getAuctionType(), status);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Auction a)) return false;
        return id == a.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
