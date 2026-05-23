package com.auction.service;

import com.auction.model.Bid;
import com.auction.model.enums.BidStatus;
import com.auction.repository.BidRepository;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

class TestBidRepository extends BidRepository {
    private final Connection conn;
    private final com.auction.model.Auction auction;

    TestBidRepository(Connection conn, com.auction.model.Auction auction) {
        this.conn = conn;
        this.auction = auction;
    }

    @Override
    public Bid save(Bid bid) {
        var sql = "INSERT INTO bids(auction_id, bidder_id, amount, placed_at, status) VALUES(?, ?, ?, ?, ?)";
        try (var ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, bid.getAuctionId());
            ps.setLong(2, bid.getBidderId());
            ps.setBigDecimal(3, bid.getAmount());
            ps.setString(4, bid.getPlacedAt().toString());
            ps.setString(5, bid.getStatus().name());
            ps.executeUpdate();
            try (var rs = ps.getGeneratedKeys()) {
                if (rs.next()) bid.setId(rs.getLong(1));
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return bid;
    }

    @Override
    public void updateStatusForAuction(long auctionId, BidStatus oldStatus, BidStatus newStatus) {
        // StandardAuction.placeBid() gestioneaza deja lista in-memory;
        // aceasta metoda persista doar in DB (no-op in teste)
    }

    @Override
    public List<Bid> findByBidderId(long bidderId) { return new ArrayList<>(); }

    @Override
    public List<Bid> findByAuctionId(long auctionId) { return new ArrayList<>(); }

    @Override
    public List<Bid> findAll() { return new ArrayList<>(); }

    @Override
    public Optional<Bid> findById(Long id) { return Optional.empty(); }

    @Override
    public Bid update(Bid bid) { return bid; }

    @Override
    public void deleteById(Long id) {}
}
