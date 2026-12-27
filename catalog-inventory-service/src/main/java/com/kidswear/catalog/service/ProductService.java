package com.kidswear.catalog.service;

import com.kidswear.catalog.dto.ProductRequest;
import com.kidswear.catalog.entity.Category;
import com.kidswear.catalog.entity.Product;
import com.kidswear.catalog.repository.CategoryRepository;
import com.kidswear.catalog.repository.ProductRepository;
import java.util.List;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// @Service marks this class as a Spring service bean containing Product business logic.
@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    // Constructor injection with two repositories: Spring injects both beans automatically
    // so ProductService can manage Products and also validate/load their parent Category.
    public ProductService(ProductRepository productRepository, CategoryRepository categoryRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
    }

    // Storefront filtering: prioritizes search keyword, then categoryId, then genderGroup,
    // and falls back to returning all active products when no filter is provided.
    @Cacheable(value = "products", key = "(#categoryId ?: 'all') + ':' + (#genderGroup ?: 'all') + ':' + (#search ?: 'all')")
    @Transactional(readOnly = true)
    public List<Product> getProducts(Long categoryId, String genderGroup, String search) {
        if (search != null && !search.isBlank()) {
            return productRepository.findByNameContainingIgnoreCaseAndIsActiveTrue(search.trim());
        }
        if (categoryId != null) {
            return productRepository.findByCategoryIdAndIsActiveTrue(categoryId);
        }
        if (genderGroup != null && !genderGroup.isBlank()) {
            return productRepository.findByGenderGroupIgnoreCaseAndIsActiveTrue(genderGroup.trim());
        }
        return productRepository.findByIsActiveTrue();
    }

    @Cacheable(value = "products", key = "#id")
    @Transactional(readOnly = true)
    public Product getProductById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Product not found with id: " + id));
    }

    @CacheEvict(value = "products", allEntries = true)
    @Transactional
    public Product createProduct(ProductRequest request) {
        Category category = findCategoryOrThrow(request.categoryId());

        Product product = new Product(
                category,
                request.name(),
                request.description(),
                request.brand(),
                request.fabric(),
                request.genderGroup()
        );
        product.setIsActive(request.isActive() != null ? request.isActive() : Boolean.TRUE);

        return productRepository.save(product);
    }

    @CacheEvict(value = "products", allEntries = true)
    @Transactional
    public Product updateProduct(Long id, ProductRequest request) {
        Product existing = getProductById(id);

        if (request.categoryId() != null) {
            existing.setCategory(findCategoryOrThrow(request.categoryId()));
        }
        if (request.name() != null) {
            existing.setName(request.name());
        }
        if (request.description() != null) {
            existing.setDescription(request.description());
        }
        if (request.brand() != null) {
            existing.setBrand(request.brand());
        }
        if (request.fabric() != null) {
            existing.setFabric(request.fabric());
        }
        if (request.genderGroup() != null) {
            existing.setGenderGroup(request.genderGroup());
        }
        if (request.isActive() != null) {
            existing.setIsActive(request.isActive());
        }

        return productRepository.save(existing);
    }

    // Soft delete: marks isActive = false instead of removing the row from PostgreSQL,
    // which is safer because existing variants, carts, and past orders still reference this product.
    @CacheEvict(value = "products", allEntries = true)
    @Transactional
    public void deleteProduct(Long id) {
        Product existing = getProductById(id);
        existing.setIsActive(Boolean.FALSE);
        productRepository.save(existing);
    }

    private Category findCategoryOrThrow(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new IllegalArgumentException("Category not found with id: " + categoryId));
    }
}
