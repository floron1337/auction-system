package com.auction.service;

import com.auction.exception.EntityNotFoundException;
import com.auction.exception.ValidationException;
import com.auction.model.Category;
import com.auction.repository.CategoryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.*;

public class CategoryService {
    private static final Logger logger = LoggerFactory.getLogger(CategoryService.class);

    // [Cerinta: Set] - categorii unice
    private final Set<Category> categorySet = new HashSet<>();
    private final CategoryRepository categoryRepo;

    public CategoryService(CategoryRepository categoryRepo) {
        this.categoryRepo = categoryRepo;
        reload();
    }

    private void reload() {
        categorySet.clear();
        categorySet.addAll(categoryRepo.findAll());
    }

    public Category create(String name, String description) throws ValidationException {
        if (name == null || name.isBlank()) throw new ValidationException("Numele categoriei nu poate fi gol.");
        if (categoryRepo.findByName(name).isPresent()) {
            throw new ValidationException("Categoria '" + name + "' exista deja.");
        }
        var cat = new Category(0, name, description);
        categoryRepo.save(cat);
        categorySet.add(cat);
        logger.info("Categorie creata: {}", name);
        return cat;
    }

    public List<Category> findAll() {
        return categoryRepo.findAll();
    }

    public Category findById(long id) throws EntityNotFoundException {
        return categoryRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Categorie", id));
    }

    // returneaza categorii sortate alfabetic (TreeSet via Comparator)
    public SortedSet<Category> findAllSorted() {
        var sorted = new TreeSet<>(Comparator.comparing(Category::getName));
        sorted.addAll(categorySet);
        return sorted;
    }
}
