package com.kidswear.catalog.repository;

import com.kidswear.catalog.entity.Category;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

// Extending JpaRepository<Category, Long> automatically gives us standard CRUD methods
// like save(), findAll(), findById(), and deleteById() without writing any raw SQL.
public interface CategoryRepository extends JpaRepository<Category, Long> {

    // Finds a single category by its URL slug (Spring Data generates the SELECT query from the method name).
    Optional<Category> findBySlug(String slug);

    // Checks if a category with this name already exists, ignoring uppercase/lowercase differences.
    boolean existsByNameIgnoreCase(String name);

    // Checks if a category with this slug already exists before creating a new one.
    boolean existsBySlug(String slug);
}
