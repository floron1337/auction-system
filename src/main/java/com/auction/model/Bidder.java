package com.auction.model;

import com.auction.model.enums.UserRole;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Bidder extends User {
    private BigDecimal balance;
    private final List<Bid> placedBids = new ArrayList<>();

    public Bidder(long id, String username, String email, String passwordHash,
                  LocalDateTime createdAt, Address address, BigDecimal balance) {
        super(id, username, email, passwordHash, createdAt, address);
        this.balance = balance;
    }

    public Bidder() {}

    @Override
    public UserRole getRole() { return UserRole.BIDDER; }

    public BigDecimal getBalance() { return balance; }
    public void setBalance(BigDecimal balance) { this.balance = balance; }

    public List<Bid> getPlacedBids() { return placedBids; }

    @Override
    public String prettyPrint() {
        return String.format("[Bidder #%d] %s | Email: %s | Sold: %s RON",
                id, username, email, balance != null ? balance.toPlainString() : "0");
    }
}
