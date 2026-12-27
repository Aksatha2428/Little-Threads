package com.kidswear.catalog.service;

import com.kidswear.catalog.dto.InventoryRequest;
import com.kidswear.catalog.entity.Inventory;
import com.kidswear.catalog.entity.ProductVariant;
import com.kidswear.catalog.repository.InventoryRepository;
import com.kidswear.catalog.repository.ProductVariantRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock
    private InventoryRepository inventoryRepository;

    @Mock
    private ProductVariantRepository productVariantRepository;

    @InjectMocks
    private InventoryService inventoryService;

    @Test
    void updateStockValidatesAndSaves() {
        ProductVariant variant = new ProductVariant();
        when(productVariantRepository.findById(10L)).thenReturn(Optional.of(variant));
        when(inventoryRepository.findByVariantId(10L)).thenReturn(Optional.empty());
        when(inventoryRepository.save(any(Inventory.class))).thenAnswer(inv -> inv.getArgument(0));

        Inventory created = inventoryService.updateStock(10L, new InventoryRequest(20, 0, 5));
        assertEquals(20, created.getAvailableQuantity());
        assertEquals(5, created.getLowStockThreshold());

        assertThrows(IllegalArgumentException.class,
                () -> inventoryService.updateStock(10L, new InventoryRequest(-1, 0, 5)));
    }

    @Test
    void reserveReleaseAndCommitStockWorkAtomically() {
        ProductVariant variant = new ProductVariant();
        Inventory inv = new Inventory(variant, 10, 0, 5);
        when(inventoryRepository.findByVariantId(10L)).thenReturn(Optional.of(inv));
        when(inventoryRepository.save(inv)).thenReturn(inv);

        inventoryService.reserveStock(10L, 4);
        assertEquals(6, inv.getAvailableQuantity());
        assertEquals(4, inv.getReservedQuantity());

        assertThrows(IllegalArgumentException.class, () -> inventoryService.reserveStock(10L, 7));

        inventoryService.releaseStock(10L, 2);
        assertEquals(8, inv.getAvailableQuantity());
        assertEquals(2, inv.getReservedQuantity());

        inventoryService.commitStock(10L, 2);
        assertEquals(8, inv.getAvailableQuantity());
        assertEquals(0, inv.getReservedQuantity());
    }
}

