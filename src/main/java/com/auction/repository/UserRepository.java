package com.auction.repository;

import com.auction.config.DatabaseConfig;
import com.auction.model.*;
import com.auction.model.enums.UserRole;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.sql.*;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UserRepository implements GenericRepository<User, Long> {
    private static final Logger logger = LoggerFactory.getLogger(UserRepository.class);

    private Connection conn() {
        return DatabaseConfig.getInstance().getConnection();
    }

    @Override
    public User save(User user) {
        var sql = """
            INSERT INTO users(username, email, password_hash, role, balance, rating,
            permissions_level, street, city, country, postal_code, created_at)
            VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """;
        try (var ps = conn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getEmail());
            ps.setString(3, user.getPasswordHash());
            ps.setString(4, user.getRole().name());
            ps.setBigDecimal(5, user instanceof Bidder b ? b.getBalance() : BigDecimal.ZERO);
            ps.setDouble(6, user instanceof Seller s ? s.getRating() : 0.0);
            ps.setInt(7, user instanceof Admin a ? a.getPermissionsLevel() : 0);
            Address addr = user.getAddress();
            ps.setString(8, addr != null ? addr.getStreet() : null);
            ps.setString(9, addr != null ? addr.getCity() : null);
            ps.setString(10, addr != null ? addr.getCountry() : null);
            ps.setString(11, addr != null ? addr.getPostalCode() : null);
            ps.setString(12, user.getCreatedAt() != null ? user.getCreatedAt().toString() : LocalDateTime.now().toString());
            ps.executeUpdate();
            try (var rs = ps.getGeneratedKeys()) {
                if (rs.next()) user.setId(rs.getLong(1));
            }
        } catch (SQLException e) {
            logger.error("Eroare la salvarea utilizatorului: {}", e.getMessage());
            throw new RuntimeException(e);
        }
        return user;
    }

    @Override
    public Optional<User> findById(Long id) {
        var sql = "SELECT * FROM users WHERE id = ?";
        try (var ps = conn().prepareStatement(sql)) {
            ps.setLong(1, id);
            try (var rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(map(rs));
            }
        } catch (SQLException e) {
            logger.error("Eroare la cautarea utilizatorului: {}", e.getMessage());
        }
        return Optional.empty();
    }

    @Override
    public List<User> findAll() {
        var list = new ArrayList<User>();
        var sql = "SELECT * FROM users";
        try (var ps = conn().prepareStatement(sql);
             var rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) {
            logger.error("Eroare la listarea utilizatorilor: {}", e.getMessage());
        }
        return list;
    }

    @Override
    public User update(User user) {
        var sql = """
            UPDATE users SET username=?, email=?, password_hash=?, balance=?, rating=?,
            permissions_level=?, street=?, city=?, country=?, postal_code=? WHERE id=?
        """;
        try (var ps = conn().prepareStatement(sql)) {
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getEmail());
            ps.setString(3, user.getPasswordHash());
            ps.setBigDecimal(4, user instanceof Bidder b ? b.getBalance() : BigDecimal.ZERO);
            ps.setDouble(5, user instanceof Seller s ? s.getRating() : 0.0);
            ps.setInt(6, user instanceof Admin a ? a.getPermissionsLevel() : 0);
            Address addr = user.getAddress();
            ps.setString(7, addr != null ? addr.getStreet() : null);
            ps.setString(8, addr != null ? addr.getCity() : null);
            ps.setString(9, addr != null ? addr.getCountry() : null);
            ps.setString(10, addr != null ? addr.getPostalCode() : null);
            ps.setLong(11, user.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.error("Eroare la actualizarea utilizatorului: {}", e.getMessage());
            throw new RuntimeException(e);
        }
        return user;
    }

    @Override
    public void deleteById(Long id) {
        var sql = "DELETE FROM users WHERE id = ?";
        try (var ps = conn().prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.error("Eroare la stergerea utilizatorului: {}", e.getMessage());
            throw new RuntimeException(e);
        }
    }

    public Optional<User> findByUsername(String username) {
        var sql = "SELECT * FROM users WHERE username = ?";
        try (var ps = conn().prepareStatement(sql)) {
            ps.setString(1, username);
            try (var rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(map(rs));
            }
        } catch (SQLException e) {
            logger.error("Eroare findByUsername: {}", e.getMessage());
        }
        return Optional.empty();
    }

    public Optional<User> findByEmail(String email) {
        var sql = "SELECT * FROM users WHERE email = ?";
        try (var ps = conn().prepareStatement(sql)) {
            ps.setString(1, email);
            try (var rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(map(rs));
            }
        } catch (SQLException e) {
            logger.error("Eroare findByEmail: {}", e.getMessage());
        }
        return Optional.empty();
    }

    private User map(ResultSet rs) throws SQLException {
        var role = UserRole.valueOf(rs.getString("role"));
        Address addr = new Address(
                rs.getString("street"), rs.getString("city"),
                rs.getString("country"), rs.getString("postal_code"));
        String createdAtStr = rs.getString("created_at");
        LocalDateTime createdAt = createdAtStr != null ? LocalDateTime.parse(createdAtStr.replace(" ", "T")) : LocalDateTime.now();
        long id = rs.getLong("id");
        String username = rs.getString("username");
        String email = rs.getString("email");
        String hash = rs.getString("password_hash");

        return switch (role) {
            case BIDDER -> {
                var b = new Bidder(id, username, email, hash, createdAt, addr,
                        rs.getBigDecimal("balance"));
                yield b;
            }
            case SELLER -> new Seller(id, username, email, hash, createdAt, addr,
                    rs.getDouble("rating"));
            case ADMIN -> new Admin(id, username, email, hash, createdAt, addr,
                    rs.getInt("permissions_level"));
        };
    }
}
