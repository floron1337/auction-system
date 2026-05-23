package com.auction.model;

import com.auction.interfaces.Auditable;
import com.auction.interfaces.Identifiable;
import com.auction.interfaces.Printable;
import com.auction.model.enums.BidStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

public class Bid implements Identifiable<Long>, Printable, Auditable {
    private long id;
    private long auctionId;
    private long bidderId;
    private BigDecimal amount;
    private LocalDateTime placedAt;
    private BidStatus status;

    public Bid(long id, long auctionId, long bidderId, BigDecimal amount,
               LocalDateTime placedAt, BidStatus status) {
        this.id = id;
        this.auctionId = auctionId;
        this.bidderId = bidderId;
        this.amount = amount;
        this.placedAt = placedAt;
        this.status = status;
    }

    public Bid() {}

    @Override
    public Long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getAuctionId() { return auctionId; }
    public void setAuctionId(long auctionId) { this.auctionId = auctionId; }

    public long getBidderId() { return bidderId; }
    public void setBidderId(long bidderId) { this.bidderId = bidderId; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public LocalDateTime getPlacedAt() { return placedAt; }
    public void setPlacedAt(LocalDateTime placedAt) { this.placedAt = placedAt; }

    public BidStatus getStatus() { return status; }
    public void setStatus(BidStatus status) { this.status = status; }

    @Override
    public String prettyPrint() {
        return String.format("[Oferta #%d] Licitatie: %d | Bidder: %d | Suma: %s RON | Status: %s | La: %s",
                id, auctionId, bidderId, amount.toPlainString(), status, placedAt);
    }

    @Override
    public String getAuditDescription() {
        return String.format("Bid[#%d, auctionId=%d, amount=%s]", id, auctionId, amount);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Bid b)) return false;
        return id == b.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
