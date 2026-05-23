package com.auction.repository;

import com.auction.config.DatabaseConfig;
import com.auction.model.Review;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ReviewRepository implements GenericRepository<Review, Long> {
    private static final Logger logger = LoggerFactory.getLogger(ReviewRepository.class);

    private Connection conn() {
        return DatabaseConfig.getInstance().getConnection();
    }

    @Override
    public Review save(Review review) {
        var sql = "INSERT INTO reviews(auction_id, reviewer_id, reviewee_id, rating, comment, created_at) VALUES(?, ?, ?, ?, ?, ?)";
        try (var ps = conn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, review.getAuctionId());
            ps.setLong(2, review.getReviewerId());
            ps.setLong(3, review.getRevieweeId());
            ps.setInt(4, review.getRating());
            ps.setString(5, review.getComment());
            ps.setString(6, review.getCreatedAt().toString());
            ps.executeUpdate();
            try (var rs = ps.getGeneratedKeys()) {
                if (rs.next()) review.setId(rs.getLong(1));
            }
        } catch (SQLException e) {
            logger.error("Eroare la salvarea review-ului: {}", e.getMessage());
            throw new RuntimeException(e);
        }
        return review;
    }

    @Override
    public Optional<Review> findById(Long id) {
        var sql = "SELECT * FROM reviews WHERE id = ?";
        try (var ps = conn().prepareStatement(sql)) {
            ps.setLong(1, id);
            try (var rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(map(rs));
            }
        } catch (SQLException e) {
            logger.error("Eroare findById review: {}", e.getMessage());
        }
        return Optional.empty();
    }

    @Override
    public List<Review> findAll() {
        var list = new ArrayList<Review>();
        var sql = "SELECT * FROM reviews ORDER BY created_at DESC";
        try (var ps = conn().prepareStatement(sql);
             var rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) {
            logger.error("Eroare findAll review: {}", e.getMessage());
        }
        return list;
    }

    @Override
    public Review update(Review review) {
        var sql = "UPDATE reviews SET rating=?, comment=? WHERE id=?";
        try (var ps = conn().prepareStatement(sql)) {
            ps.setInt(1, review.getRating());
            ps.setString(2, review.getComment());
            ps.setLong(3, review.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.error("Eroare update review: {}", e.getMessage());
            throw new RuntimeException(e);
        }
        return review;
    }

    @Override
    public void deleteById(Long id) {
        var sql = "DELETE FROM reviews WHERE id = ?";
        try (var ps = conn().prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.error("Eroare deleteById review: {}", e.getMessage());
            throw new RuntimeException(e);
        }
    }

    public List<Review> findByRevieweeId(long revieweeId) {
        var list = new ArrayList<Review>();
        var sql = "SELECT * FROM reviews WHERE reviewee_id = ? ORDER BY created_at DESC";
        try (var ps = conn().prepareStatement(sql)) {
            ps.setLong(1, revieweeId);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) {
            logger.error("Eroare findByRevieweeId: {}", e.getMessage());
        }
        return list;
    }

    public boolean existsByAuctionAndReviewer(long auctionId, long reviewerId) {
        var sql = "SELECT COUNT(*) FROM reviews WHERE auction_id=? AND reviewer_id=?";
        try (var ps = conn().prepareStatement(sql)) {
            ps.setLong(1, auctionId);
            ps.setLong(2, reviewerId);
            try (var rs = ps.executeQuery()) {
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            logger.error("Eroare existsByAuctionAndReviewer: {}", e.getMessage());
            return false;
        }
    }

    private Review map(ResultSet rs) throws SQLException {
        String createdAtStr = rs.getString("created_at");
        LocalDateTime createdAt = LocalDateTime.parse(createdAtStr.replace(" ", "T"));
        return new Review(
                rs.getLong("id"),
                rs.getLong("auction_id"),
                rs.getLong("reviewer_id"),
                rs.getLong("reviewee_id"),
                rs.getInt("rating"),
                rs.getString("comment"),
                createdAt);
    }
}
