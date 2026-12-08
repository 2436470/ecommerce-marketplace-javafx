package com.marketplace.products.service;

import com.marketplace.products.model.Category;
import com.marketplace.products.repository.CategoryRepository;

import java.util.List;

public class CategoryService {
    private final CategoryRepository categoryRepository = new CategoryRepository();

    public List<Category> getAll() {
        return categoryRepository.findAll();
    }

    public List<Category> getAllWithCounts() {
        return categoryRepository.findAllWithCounts();
    }

    public Category save(Category category) {
        String name = category.getName() == null ? "" : category.getName().trim();
        if (name.isEmpty()) {
            throw new IllegalArgumentException("Category name is required.");
        }
        if (categoryRepository.existsByName(name, category.getId() == 0 ? null : category.getId())) {
            throw new IllegalArgumentException("Category name already exists.");
        }
        category.setName(name);
        return categoryRepository.save(category);
    }

    public void delete(Category category) {
        categoryRepository.delete(category.getId());
    }
}
