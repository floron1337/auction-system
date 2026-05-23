package com.auction.service;

import com.auction.config.DatabaseConfig;
import com.auction.model.*;
import com.auction.model.enums.UserRole;
import com.auction.repository.UserRepository;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

// Repository de test care foloseste conexiunea in-memory
class TestUserRepository extends UserRepository {
    private final Connection conn;

    TestUserRepository(Connection conn) {
        this.conn = conn;
    }

    @Override
    public User save(User user) {
        var sql = """
            INSERT INTO users(username, email, password_hash, role, balance, rating,
            permissions_level, street, city, country, postal_code, created_at)
            VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """;
        try (var ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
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
            ps.setString(12, LocalDateTime.now().toString());
            ps.executeUpdate();
            try (var rs = ps.getGeneratedKeys()) {
                if (rs.next()) user.setId(rs.getLong(1));
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return user;
    }

    @Override
    public Optional<User> findByUsername(String username) {
        var sql = "SELECT * FROM users WHERE username = ?";
        try (var ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (var rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return Optional.empty();
    }

    @Override
    public Optional<User> findByEmail(String email) {
        var sql = "SELECT * FROM users WHERE email = ?";
        try (var ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            try (var rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return Optional.empty();
    }

    @Override
    public Optional<User> findById(Long id) {
        var sql = "SELECT * FROM users WHERE id = ?";
        try (var ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (var rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return Optional.empty();
    }

    @Override
    public User update(User user) { return user; }

    @Override
    public List<User> findAll() { return new ArrayList<>(); }

    @Override
    public void deleteById(Long id) {}

    private User mapRow(ResultSet rs) throws SQLException {
        var role = UserRole.valueOf(rs.getString("role"));
        long id = rs.getLong("id");
        String username = rs.getString("username");
        String email = rs.getString("email");
        String hash = rs.getString("password_hash");
        LocalDateTime createdAt = LocalDateTime.now();
        return switch (role) {
            case BIDDER -> new Bidder(id, username, email, hash, createdAt, null, rs.getBigDecimal("balance"));
            case SELLER -> new Seller(id, username, email, hash, createdAt, null, rs.getDouble("rating"));
            case ADMIN -> new Admin(id, username, email, hash, createdAt, null, rs.getInt("permissions_level"));
        };
    }
}
