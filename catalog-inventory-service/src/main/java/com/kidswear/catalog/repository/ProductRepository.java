package com.kidswear.catalog.repository;

import com.kidswear.catalog.entity.Product;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

// Spring Data JPA reads each method name (e.g., findBy...AndIsActiveTrue) and
// automatically generates the matching SQL SELECT + WHERE query at startup.
public interface ProductRepository extends JpaRepository<Product, Long> {

    // Returns all active products for storefront browsing (WHERE is_active = true).
    @EntityGraph(attributePaths = "category")
    List<Product> findByIsActiveTrue();

    // Filters active products belonging to a specific category ID.
    @EntityGraph(attributePaths = "category")
    List<Product> findByCategoryIdAndIsActiveTrue(Long categoryId);

    // Filters active products by gender group (e.g., Boys, Girls, Unisex), ignoring letter case.
    @EntityGraph(attributePaths = "category")
    List<Product> findByGenderGroupIgnoreCaseAndIsActiveTrue(String genderGroup);

    // Searches active products whose name contains the keyword (case-insensitive LIKE %keyword%).
    @EntityGraph(attributePaths = "category")
    List<Product> findByNameContainingIgnoreCaseAndIsActiveTrue(String keyword);
}
