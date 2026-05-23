package com.auction.repository;

import com.auction.config.DatabaseConfig;
import com.auction.model.Payment;
import com.auction.model.enums.PaymentMethod;
import com.auction.model.enums.PaymentStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PaymentRepository implements GenericRepository<Payment, Long> {
    private static final Logger logger = LoggerFactory.getLogger(PaymentRepository.class);

    private Connection conn() {
        return DatabaseConfig.getInstance().getConnection();
    }

    @Override
    public Payment save(Payment payment) {
        var sql = "INSERT INTO payments(auction_id, bidder_id, amount, method, status, paid_at) VALUES(?, ?, ?, ?, ?, ?)";
        try (var ps = conn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, payment.getAuctionId());
            ps.setLong(2, payment.getBidderId());
            ps.setBigDecimal(3, payment.getAmount());
            ps.setString(4, payment.getMethod().name());
            ps.setString(5, payment.getStatus().name());
            ps.setString(6, payment.getPaidAt().toString());
            ps.executeUpdate();
            try (var rs = ps.getGeneratedKeys()) {
                if (rs.next()) payment.setId(rs.getLong(1));
            }
        } catch (SQLException e) {
            logger.error("Eroare la salvarea platii: {}", e.getMessage());
            throw new RuntimeException(e);
        }
        return payment;
    }

    @Override
    public Optional<Payment> findById(Long id) {
        var sql = "SELECT * FROM payments WHERE id = ?";
        try (var ps = conn().prepareStatement(sql)) {
            ps.setLong(1, id);
            try (var rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(map(rs));
            }
        } catch (SQLException e) {
            logger.error("Eroare la cautarea platii: {}", e.getMessage());
        }
        return Optional.empty();
    }

    @Override
    public List<Payment> findAll() {
        var list = new ArrayList<Payment>();
        var sql = "SELECT * FROM payments ORDER BY paid_at DESC";
        try (var ps = conn().prepareStatement(sql);
             var rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) {
            logger.error("Eroare la listarea platilor: {}", e.getMessage());
        }
        return list;
    }

    @Override
    public Payment update(Payment payment) {
        var sql = "UPDATE payments SET status = ? WHERE id = ?";
        try (var ps = conn().prepareStatement(sql)) {
            ps.setString(1, payment.getStatus().name());
            ps.setLong(2, payment.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.error("Eroare la actualizarea platii: {}", e.getMessage());
            throw new RuntimeException(e);
        }
        return payment;
    }

    @Override
    public void deleteById(Long id) {
        var sql = "DELETE FROM payments WHERE id = ?";
        try (var ps = conn().prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.error("Eroare la stergerea platii: {}", e.getMessage());
            throw new RuntimeException(e);
        }
    }

    public Optional<Payment> findByAuctionId(long auctionId) {
        var sql = "SELECT * FROM payments WHERE auction_id = ?";
        try (var ps = conn().prepareStatement(sql)) {
            ps.setLong(1, auctionId);
            try (var rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(map(rs));
            }
        } catch (SQLException e) {
            logger.error("Eroare findByAuctionId plata: {}", e.getMessage());
        }
        return Optional.empty();
    }

    public List<Payment> findByBidderId(long bidderId) {
        var list = new ArrayList<Payment>();
        var sql = "SELECT * FROM payments WHERE bidder_id = ?";
        try (var ps = conn().prepareStatement(sql)) {
            ps.setLong(1, bidderId);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) {
            logger.error("Eroare findByBidderId plata: {}", e.getMessage());
        }
        return list;
    }

    private Payment map(ResultSet rs) throws SQLException {
        String paidAtStr = rs.getString("paid_at");
        LocalDateTime paidAt = LocalDateTime.parse(paidAtStr.replace(" ", "T"));
        return new Payment(
                rs.getLong("id"),
                rs.getLong("auction_id"),
                rs.getLong("bidder_id"),
                rs.getBigDecimal("amount"),
                PaymentMethod.valueOf(rs.getString("method")),
                PaymentStatus.valueOf(rs.getString("status")),
                paidAt);
    }
}
