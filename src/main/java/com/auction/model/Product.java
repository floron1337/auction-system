package com.auction.model;

import com.auction.interfaces.Auditable;
import com.auction.interfaces.Identifiable;
import com.auction.interfaces.Printable;
import com.auction.model.enums.ProductCondition;
import java.util.Objects;

public class Product implements Identifiable<Long>, Printable, Auditable {
    private long id;
    private String title;
    private String description;
    private ProductCondition condition;
    private Category category;
    private Seller seller;

    public Product(long id, String title, String description,
                   ProductCondition condition, Category category, Seller seller) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.condition = condition;
        this.category = category;
        this.seller = seller;
    }

    public Product() {}

    @Override
    public Long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public ProductCondition getCondition() { return condition; }
    public void setCondition(ProductCondition condition) { this.condition = condition; }

    public Category getCategory() { return category; }
    public void setCategory(Category category) { this.category = category; }

    public Seller getSeller() { return seller; }
    public void setSeller(Seller seller) { this.seller = seller; }

    @Override
    public String prettyPrint() {
        return String.format("[Produs #%d] %s | Stare: %s | Categorie: %s",
                id, title, condition, category != null ? category.getName() : "N/A");
    }

    @Override
    public String getAuditDescription() {
        return String.format("Product[#%d, title=%s]", id, title);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Product p)) return false;
        return id == p.id && Objects.equals(title, p.title);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, title);
    }
}
