package com.kidswear.catalog.service;

import com.kidswear.catalog.dto.InventoryRequest;
import com.kidswear.catalog.entity.Inventory;
import com.kidswear.catalog.entity.ProductVariant;
import com.kidswear.catalog.repository.InventoryRepository;
import com.kidswear.catalog.repository.ProductVariantRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// @Service marks this class as the business logic layer for Inventory stock tracking.
@Service
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final ProductVariantRepository productVariantRepository;

    // Constructor injection for both repositories to manage stock and verify variant existence.
    public InventoryService(
            InventoryRepository inventoryRepository,
            ProductVariantRepository productVariantRepository) {
        this.inventoryRepository = inventoryRepository;
        this.productVariantRepository = productVariantRepository;
    }

    @Transactional(readOnly = true)
    public Inventory getInventoryByVariantId(Long variantId) {
        return inventoryRepository.findByVariantId(variantId)
                .orElseThrow(() -> new IllegalArgumentException("Inventory not found for variant id: " + variantId));
    }

    @Transactional
    public Inventory updateStock(Long variantId, InventoryRequest request) {
        validateNonNegative(request.availableQuantity(), "availableQuantity");
        validateNonNegative(request.reservedQuantity(), "reservedQuantity");
        validateNonNegative(request.lowStockThreshold(), "lowStockThreshold");

        ProductVariant variant = productVariantRepository.findById(variantId)
                .orElseThrow(() -> new IllegalArgumentException("Product variant not found with id: " + variantId));

        Inventory inventory = inventoryRepository.findByVariantId(variantId)
                .orElseGet(() -> new Inventory(variant, 0, 0, 5));

        if (request.availableQuantity() != null) {
            inventory.setAvailableQuantity(request.availableQuantity());
        }
        if (request.reservedQuantity() != null) {
            inventory.setReservedQuantity(request.reservedQuantity());
        }
        if (request.lowStockThreshold() != null) {
            inventory.setLowStockThreshold(request.lowStockThreshold());
        }

        return inventoryRepository.save(inventory);
    }

    @Transactional(readOnly = true)
    public List<Inventory> getLowStockItems() {
        return inventoryRepository.findLowStockItems();
    }

    private void validateNonNegative(Integer value, String fieldName) {
        if (value != null && value < 0) {
            throw new IllegalArgumentException(fieldName + " cannot be negative");
        }
    }
}
