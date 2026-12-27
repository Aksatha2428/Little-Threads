package com.kidswear.catalog.repository;

import com.kidswear.catalog.entity.Inventory;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

// Spring Data JPA repository for stock lookups and low-stock alerts on the inventory table.
public interface InventoryRepository extends JpaRepository<Inventory, Long> {

    // Finds the inventory row for a specific ProductVariant ID.
    Optional<Inventory> findByVariantId(Long variantId);

    // Returns all inventory rows where available stock is at or below the low-stock threshold.
    @Query("SELECT i FROM Inventory i WHERE i.availableQuantity <= i.lowStockThreshold")
    List<Inventory> findLowStockItems();
}
