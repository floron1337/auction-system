package com.auction.repository;

import com.auction.config.DatabaseConfig;
import com.auction.model.Category;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CategoryRepository implements GenericRepository<Category, Long> {
    private static final Logger logger = LoggerFactory.getLogger(CategoryRepository.class);

    private Connection conn() {
        return DatabaseConfig.getInstance().getConnection();
    }

    @Override
    public Category save(Category cat) {
        var sql = "INSERT INTO categories(name, description) VALUES(?, ?)";
        try (var ps = conn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, cat.getName());
            ps.setString(2, cat.getDescription());
            ps.executeUpdate();
            try (var rs = ps.getGeneratedKeys()) {
                if (rs.next()) cat.setId(rs.getLong(1));
            }
        } catch (SQLException e) {
            logger.error("Eroare la salvarea categoriei: {}", e.getMessage());
            throw new RuntimeException(e);
        }
        return cat;
    }

    @Override
    public Optional<Category> findById(Long id) {
        var sql = "SELECT * FROM categories WHERE id = ?";
        try (var ps = conn().prepareStatement(sql)) {
            ps.setLong(1, id);
            try (var rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(map(rs));
            }
        } catch (SQLException e) {
            logger.error("Eroare la cautarea categoriei: {}", e.getMessage());
        }
        return Optional.empty();
    }

    @Override
    public List<Category> findAll() {
        var list = new ArrayList<Category>();
        var sql = "SELECT * FROM categories ORDER BY name";
        try (var ps = conn().prepareStatement(sql);
             var rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) {
            logger.error("Eroare la listarea categoriilor: {}", e.getMessage());
        }
        return list;
    }

    @Override
    public Category update(Category cat) {
        var sql = "UPDATE categories SET name = ?, description = ? WHERE id = ?";
        try (var ps = conn().prepareStatement(sql)) {
            ps.setString(1, cat.getName());
            ps.setString(2, cat.getDescription());
            ps.setLong(3, cat.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.error("Eroare la actualizarea categoriei: {}", e.getMessage());
            throw new RuntimeException(e);
        }
        return cat;
    }

    @Override
    public void deleteById(Long id) {
        var sql = "DELETE FROM categories WHERE id = ?";
        try (var ps = conn().prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.error("Eroare la stergerea categoriei: {}", e.getMessage());
            throw new RuntimeException(e);
        }
    }

    public Optional<Category> findByName(String name) {
        var sql = "SELECT * FROM categories WHERE name = ?";
        try (var ps = conn().prepareStatement(sql)) {
            ps.setString(1, name);
            try (var rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(map(rs));
            }
        } catch (SQLException e) {
            logger.error("Eroare findByName categorie: {}", e.getMessage());
        }
        return Optional.empty();
    }

    private Category map(ResultSet rs) throws SQLException {
        return new Category(rs.getLong("id"), rs.getString("name"), rs.getString("description"));
    }
}
