package com.auction.repository;

import com.auction.config.DatabaseConfig;
import com.auction.model.Bid;
import com.auction.model.enums.BidStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.sql.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class BidRepository implements GenericRepository<Bid, Long> {
    private static final Logger logger = LoggerFactory.getLogger(BidRepository.class);

    private Connection conn() {
        return DatabaseConfig.getInstance().getConnection();
    }

    @Override
    public Bid save(Bid bid) {
        var sql = "INSERT INTO bids(auction_id, bidder_id, amount, placed_at, status) VALUES(?, ?, ?, ?, ?)";
        try (var ps = conn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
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
            logger.error("Eroare la salvarea ofertei: {}", e.getMessage());
            throw new RuntimeException(e);
        }
        return bid;
    }

    @Override
    public Optional<Bid> findById(Long id) {
        var sql = "SELECT * FROM bids WHERE id = ?";
        try (var ps = conn().prepareStatement(sql)) {
            ps.setLong(1, id);
            try (var rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(map(rs));
            }
        } catch (SQLException e) {
            logger.error("Eroare la cautarea ofertei: {}", e.getMessage());
        }
        return Optional.empty();
    }

    @Override
    public List<Bid> findAll() {
        var list = new ArrayList<Bid>();
        var sql = "SELECT * FROM bids ORDER BY placed_at DESC";
        try (var ps = conn().prepareStatement(sql);
             var rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) {
            logger.error("Eroare la listarea ofertelor: {}", e.getMessage());
        }
        return list;
    }

    @Override
    public Bid update(Bid bid) {
        var sql = "UPDATE bids SET status = ? WHERE id = ?";
        try (var ps = conn().prepareStatement(sql)) {
            ps.setString(1, bid.getStatus().name());
            ps.setLong(2, bid.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.error("Eroare la actualizarea ofertei: {}", e.getMessage());
            throw new RuntimeException(e);
        }
        return bid;
    }

    @Override
    public void deleteById(Long id) {
        var sql = "DELETE FROM bids WHERE id = ?";
        try (var ps = conn().prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.error("Eroare la stergerea ofertei: {}", e.getMessage());
            throw new RuntimeException(e);
        }
    }

    public List<Bid> findByAuctionId(long auctionId) {
        var list = new ArrayList<Bid>();
        var sql = "SELECT * FROM bids WHERE auction_id = ? ORDER BY amount DESC";
        try (var ps = conn().prepareStatement(sql)) {
            ps.setLong(1, auctionId);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) {
            logger.error("Eroare findByAuctionId: {}", e.getMessage());
        }
        return list;
    }

    public List<Bid> findByBidderId(long bidderId) {
        var list = new ArrayList<Bid>();
        var sql = "SELECT * FROM bids WHERE bidder_id = ? ORDER BY placed_at DESC";
        try (var ps = conn().prepareStatement(sql)) {
            ps.setLong(1, bidderId);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) {
            logger.error("Eroare findByBidderId: {}", e.getMessage());
        }
        return list;
    }

    public void updateStatusForAuction(long auctionId, BidStatus oldStatus, BidStatus newStatus) {
        var sql = "UPDATE bids SET status = ? WHERE auction_id = ? AND status = ?";
        try (var ps = conn().prepareStatement(sql)) {
            ps.setString(1, newStatus.name());
            ps.setLong(2, auctionId);
            ps.setString(3, oldStatus.name());
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.error("Eroare la actualizarea statusurilor ofertelor: {}", e.getMessage());
        }
    }

    private Bid map(ResultSet rs) throws SQLException {
        String placedAtStr = rs.getString("placed_at");
        LocalDateTime placedAt = LocalDateTime.parse(placedAtStr.replace(" ", "T"));
        return new Bid(
                rs.getLong("id"),
                rs.getLong("auction_id"),
                rs.getLong("bidder_id"),
                rs.getBigDecimal("amount"),
                placedAt,
                BidStatus.valueOf(rs.getString("status")));
    }
}
