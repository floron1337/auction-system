package com.auction.repository;

import com.auction.config.DatabaseConfig;
import com.auction.model.*;
import com.auction.model.enums.ProductCondition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ProductRepository implements GenericRepository<Product, Long> {
    private static final Logger logger = LoggerFactory.getLogger(ProductRepository.class);
    private final UserRepository userRepo;
    private final CategoryRepository categoryRepo;

    public ProductRepository(UserRepository userRepo, CategoryRepository categoryRepo) {
        this.userRepo = userRepo;
        this.categoryRepo = categoryRepo;
    }

    private Connection conn() {
        return DatabaseConfig.getInstance().getConnection();
    }

    @Override
    public Product save(Product product) {
        var sql = "INSERT INTO products(seller_id, category_id, title, description, condition) VALUES(?, ?, ?, ?, ?)";
        try (var ps = conn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, product.getSeller().getId());
            if (product.getCategory() != null) ps.setLong(2, product.getCategory().getId());
            else ps.setNull(2, Types.INTEGER);
            ps.setString(3, product.getTitle());
            ps.setString(4, product.getDescription());
            ps.setString(5, product.getCondition().name());
            ps.executeUpdate();
            try (var rs = ps.getGeneratedKeys()) {
                if (rs.next()) product.setId(rs.getLong(1));
            }
        } catch (SQLException e) {
            logger.error("Eroare la salvarea produsului: {}", e.getMessage());
            throw new RuntimeException(e);
        }
        return product;
    }

    @Override
    public Optional<Product> findById(Long id) {
        var sql = "SELECT * FROM products WHERE id = ?";
        try (var ps = conn().prepareStatement(sql)) {
            ps.setLong(1, id);
            try (var rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(map(rs));
            }
        } catch (SQLException e) {
            logger.error("Eroare la cautarea produsului: {}", e.getMessage());
        }
        return Optional.empty();
    }

    @Override
    public List<Product> findAll() {
        var list = new ArrayList<Product>();
        var sql = "SELECT * FROM products";
        try (var ps = conn().prepareStatement(sql);
             var rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) {
            logger.error("Eroare la listarea produselor: {}", e.getMessage());
        }
        return list;
    }

    @Override
    public Product update(Product product) {
        var sql = "UPDATE products SET seller_id=?, category_id=?, title=?, description=?, condition=? WHERE id=?";
        try (var ps = conn().prepareStatement(sql)) {
            ps.setLong(1, product.getSeller().getId());
            if (product.getCategory() != null) ps.setLong(2, product.getCategory().getId());
            else ps.setNull(2, Types.INTEGER);
            ps.setString(3, product.getTitle());
            ps.setString(4, product.getDescription());
            ps.setString(5, product.getCondition().name());
            ps.setLong(6, product.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.error("Eroare la actualizarea produsului: {}", e.getMessage());
            throw new RuntimeException(e);
        }
        return product;
    }

    @Override
    public void deleteById(Long id) {
        var sql = "DELETE FROM products WHERE id = ?";
        try (var ps = conn().prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.error("Eroare la stergerea produsului: {}", e.getMessage());
            throw new RuntimeException(e);
        }
    }

    public List<Product> findBySellerId(long sellerId) {
        var list = new ArrayList<Product>();
        var sql = "SELECT * FROM products WHERE seller_id = ?";
        try (var ps = conn().prepareStatement(sql)) {
            ps.setLong(1, sellerId);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) {
            logger.error("Eroare findBySellerId produs: {}", e.getMessage());
        }
        return list;
    }

    private Product map(ResultSet rs) throws SQLException {
        var product = new Product();
        product.setId(rs.getLong("id"));
        product.setTitle(rs.getString("title"));
        product.setDescription(rs.getString("description"));
        product.setCondition(ProductCondition.valueOf(rs.getString("condition")));
        long sellerId = rs.getLong("seller_id");
        userRepo.findById(sellerId).ifPresent(u -> product.setSeller((Seller) u));
        long catId = rs.getLong("category_id");
        if (!rs.wasNull()) {
            categoryRepo.findById(catId).ifPresent(product::setCategory);
        }
        return product;
    }
}
