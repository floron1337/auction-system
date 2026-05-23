package com.auction.repository;

import com.auction.config.DatabaseConfig;
import com.auction.model.*;
import com.auction.model.enums.AuctionStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class AuctionRepository implements GenericRepository<Auction, Long> {
    private static final Logger logger = LoggerFactory.getLogger(AuctionRepository.class);
    private final ProductRepository productRepo;
    private final UserRepository userRepo;
    private final BidRepository bidRepo;

    public AuctionRepository(ProductRepository productRepo, UserRepository userRepo, BidRepository bidRepo) {
        this.productRepo = productRepo;
        this.userRepo = userRepo;
        this.bidRepo = bidRepo;
    }

    private Connection conn() {
        return DatabaseConfig.getInstance().getConnection();
    }

    @Override
    public Auction save(Auction auction) {
        var sql = """
            INSERT INTO auctions(product_id, type, starting_price, current_price, reserve_price,
            floor_price, price_drop_per_hour, start_time, end_time, status)
            VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """;
        try (var ps = conn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, auction.getProduct().getId());
            ps.setString(2, auction.getAuctionType());
            ps.setBigDecimal(3, auction.getStartingPrice());
            ps.setBigDecimal(4, auction.getCurrentPrice());
            setAuctionTypeFields(ps, auction);
            ps.setString(8, auction.getStartTime().toString());
            ps.setString(9, auction.getEndTime().toString());
            ps.setString(10, auction.getStatus().name());
            ps.executeUpdate();
            try (var rs = ps.getGeneratedKeys()) {
                if (rs.next()) auction.setId(rs.getLong(1));
            }
        } catch (SQLException e) {
            logger.error("Eroare la salvarea licitatiei: {}", e.getMessage());
            throw new RuntimeException(e);
        }
        return auction;
    }

    private void setAuctionTypeFields(PreparedStatement ps, Auction auction) throws SQLException {
        if (auction instanceof StandardAuction sa) {
            ps.setBigDecimal(5, sa.getReservePrice());
            ps.setNull(6, Types.REAL);
            ps.setNull(7, Types.REAL);
        } else if (auction instanceof DutchAuction da) {
            ps.setNull(5, Types.REAL);
            ps.setBigDecimal(6, da.getFloorPrice());
            ps.setBigDecimal(7, da.getPriceDropPerHour());
        } else {
            ps.setNull(5, Types.REAL);
            ps.setNull(6, Types.REAL);
            ps.setNull(7, Types.REAL);
        }
    }

    @Override
    public Optional<Auction> findById(Long id) {
        var sql = "SELECT * FROM auctions WHERE id = ?";
        try (var ps = conn().prepareStatement(sql)) {
            ps.setLong(1, id);
            try (var rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(map(rs));
            }
        } catch (SQLException e) {
            logger.error("Eroare la cautarea licitatiei: {}", e.getMessage());
        }
        return Optional.empty();
    }

    @Override
    public List<Auction> findAll() {
        var list = new ArrayList<Auction>();
        var sql = "SELECT * FROM auctions ORDER BY id";
        try (var ps = conn().prepareStatement(sql);
             var rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) {
            logger.error("Eroare la listarea licitatiilor: {}", e.getMessage());
        }
        return list;
    }

    @Override
    public Auction update(Auction auction) {
        var sql = """
            UPDATE auctions SET status=?, current_price=?, winner_id=?,
            reserve_price=?, floor_price=?, price_drop_per_hour=? WHERE id=?
        """;
        try (var ps = conn().prepareStatement(sql)) {
            ps.setString(1, auction.getStatus().name());
            ps.setBigDecimal(2, auction.getCurrentPrice());
            ps.setNull(3, Types.INTEGER);
            if (auction instanceof StandardAuction sa) {
                ps.setBigDecimal(4, sa.getReservePrice());
                ps.setNull(5, Types.REAL);
                ps.setNull(6, Types.REAL);
            } else if (auction instanceof DutchAuction da) {
                ps.setNull(4, Types.REAL);
                ps.setBigDecimal(5, da.getFloorPrice());
                ps.setBigDecimal(6, da.getPriceDropPerHour());
            } else {
                ps.setNull(4, Types.REAL);
                ps.setNull(5, Types.REAL);
                ps.setNull(6, Types.REAL);
            }
            ps.setLong(7, auction.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.error("Eroare la actualizarea licitatiei: {}", e.getMessage());
            throw new RuntimeException(e);
        }
        return auction;
    }

    public void updateStatusAndWinner(long auctionId, AuctionStatus status, Long winnerId) {
        var sql = "UPDATE auctions SET status=?, winner_id=? WHERE id=?";
        try (var ps = conn().prepareStatement(sql)) {
            ps.setString(1, status.name());
            if (winnerId != null) ps.setLong(2, winnerId);
            else ps.setNull(2, Types.INTEGER);
            ps.setLong(3, auctionId);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.error("Eroare la actualizarea statusului licitatiei: {}", e.getMessage());
        }
    }

    @Override
    public void deleteById(Long id) {
        var sql = "DELETE FROM auctions WHERE id = ?";
        try (var ps = conn().prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.error("Eroare la stergerea licitatiei: {}", e.getMessage());
            throw new RuntimeException(e);
        }
    }

    public List<Auction> findByStatus(AuctionStatus status) {
        var list = new ArrayList<Auction>();
        var sql = "SELECT * FROM auctions WHERE status = ? ORDER BY end_time";
        try (var ps = conn().prepareStatement(sql)) {
            ps.setString(1, status.name());
            try (var rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) {
            logger.error("Eroare findByStatus: {}", e.getMessage());
        }
        return list;
    }

    public List<Auction> findBySellerId(long sellerId) {
        var list = new ArrayList<Auction>();
        var sql = "SELECT a.* FROM auctions a JOIN products p ON a.product_id = p.id WHERE p.seller_id = ?";
        try (var ps = conn().prepareStatement(sql)) {
            ps.setLong(1, sellerId);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) {
            logger.error("Eroare findBySellerId: {}", e.getMessage());
        }
        return list;
    }

    private Auction map(ResultSet rs) throws SQLException {
        String type = rs.getString("type");
        long productId = rs.getLong("product_id");
        Product product = productRepo.findById(productId).orElse(null);
        Seller seller = null;
        if (product != null) seller = product.getSeller();

        String startStr = rs.getString("start_time");
        String endStr = rs.getString("end_time");
        LocalDateTime startTime = LocalDateTime.parse(startStr.replace(" ", "T"));
        LocalDateTime endTime = LocalDateTime.parse(endStr.replace(" ", "T"));
        AuctionStatus status = AuctionStatus.valueOf(rs.getString("status"));
        BigDecimal startingPrice = rs.getBigDecimal("starting_price");
        long id = rs.getLong("id");

        Auction auction = switch (type) {
            case "STANDARD" -> {
                var sa = new StandardAuction(id, product, seller, startingPrice,
                        rs.getBigDecimal("reserve_price"), startTime, endTime, status);
                yield sa;
            }
            case "DUTCH" -> {
                BigDecimal drop = rs.getBigDecimal("price_drop_per_hour");
                BigDecimal floor = rs.getBigDecimal("floor_price");
                yield new DutchAuction(id, product, seller, startingPrice,
                        drop != null ? drop : BigDecimal.ZERO,
                        floor != null ? floor : BigDecimal.ZERO,
                        startTime, endTime, status);
            }
            default -> new SealedBidAuction(id, product, seller, startingPrice, startTime, endTime, status);
        };

        // incarca ofertele
        var bids = bidRepo.findByAuctionId(id);
        auction.setBids(bids);
        return auction;
    }
}
