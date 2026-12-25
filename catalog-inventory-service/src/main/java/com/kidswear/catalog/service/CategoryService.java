package com.kidswear.catalog.service;

import com.kidswear.catalog.entity.Category;
import com.kidswear.catalog.repository.CategoryRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// @Service marks this class as a Spring service bean containing business logic.
@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;

    // Constructor injection: Spring automatically passes the CategoryRepository bean here.
    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    // @Transactional(readOnly = true) optimizes read queries by skipping dirty-checking overhead.
    @Transactional(readOnly = true)
    public List<Category> getAllCategories() {
        return categoryRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Category getCategoryById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Category not found with id: " + id));
    }

    // @Transactional wraps write operations in a database transaction (rolls back on error).
    @Transactional
    public Category createCategory(String name, String slug, String description) {
        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new IllegalArgumentException("Category already exists with name: " + name);
        }
        if (categoryRepository.existsBySlug(slug)) {
            throw new IllegalArgumentException("Category already exists with slug: " + slug);
        }

        Category category = new Category(name, slug, description);
        return categoryRepository.save(category);
    }

    @Transactional
    public Category updateCategory(Long id, String name, String slug, String description) {
        Category existing = getCategoryById(id);

        if (!existing.getName().equalsIgnoreCase(name)
                && categoryRepository.existsByNameIgnoreCase(name)) {
            throw new IllegalArgumentException("Category already exists with name: " + name);
        }
        if (!existing.getSlug().equals(slug)
                && categoryRepository.existsBySlug(slug)) {
            throw new IllegalArgumentException("Category already exists with slug: " + slug);
        }

        existing.setName(name);
        existing.setSlug(slug);
        existing.setDescription(description);
        return categoryRepository.save(existing);
    }

    @Transactional
    public void deleteCategory(Long id) {
        if (!categoryRepository.existsById(id)) {
            throw new IllegalArgumentException("Category not found with id: " + id);
        }
        categoryRepository.deleteById(id);
    }
}
