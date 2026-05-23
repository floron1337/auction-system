package com.auction.service;

import com.auction.exception.EntityNotFoundException;
import com.auction.exception.ValidationException;
import com.auction.model.*;
import com.auction.model.enums.ProductCondition;
import com.auction.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.List;

public class ProductService {
    private static final Logger logger = LoggerFactory.getLogger(ProductService.class);
    private final ProductRepository productRepo;
    private final CategoryService categoryService;

    public ProductService(ProductRepository productRepo, CategoryService categoryService) {
        this.productRepo = productRepo;
        this.categoryService = categoryService;
    }

    public Product create(Seller seller, String title, String description,
                          ProductCondition condition, long categoryId) throws ValidationException, EntityNotFoundException {
        if (title == null || title.isBlank()) throw new ValidationException("Titlul produsului nu poate fi gol.");
        Category cat = categoryService.findById(categoryId);
        var product = new Product(0, title, description, condition, cat, seller);
        productRepo.save(product);
        logger.info("Produs creat: {} de catre {}", title, seller.getUsername());
        return product;
    }

    public List<Product> findBySeller(long sellerId) {
        return productRepo.findBySellerId(sellerId);
    }

    public Product findById(long id) throws EntityNotFoundException {
        return productRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Produs", id));
    }

    public List<Product> findAll() {
        return productRepo.findAll();
    }
}
