package com.ecommerce.orders.service;

import com.ecommerce.orders.entity.OrderItem;
import com.ecommerce.orders.entity.SkuInventory;
import com.ecommerce.orders.exception.InsufficientStockException;
import com.ecommerce.orders.exception.ResourceNotFoundException;
import com.ecommerce.orders.repository.SkuInventoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
public class InventoryService {

    private final SkuInventoryRepository skuInventoryRepository;

    public InventoryService(SkuInventoryRepository skuInventoryRepository) {
        this.skuInventoryRepository = skuInventoryRepository;
    }

    @Transactional(readOnly = true)
    public List<SkuInventory> listAllSkus() {
        return skuInventoryRepository.findAllByOrderBySkuIdAsc();
    }

    @Transactional(readOnly = true)
    public Map<Long, SkuInventory> getSkuMap(Collection<Long> skuIds) {
        if (skuIds == null || skuIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, SkuInventory> result = new LinkedHashMap<>();
        for (SkuInventory sku : skuInventoryRepository.findAllById(skuIds)) {
            result.put(sku.getSkuId(), sku);
        }
        return result;
    }

    /**
     * Reserves stock for all requested SKUs inside the active transaction.
     * Iterates in ascending skuId order while acquiring pessimistic write locks
     * to prevent overselling and eliminate lock-order deadlocks.
     */
    @Transactional
    public Map<Long, SkuInventory> reserveStock(Map<Long, Integer> sortedSkuQuantities) {
        Map<Long, SkuInventory> lockedSkus = new LinkedHashMap<>();
        for (Map.Entry<Long, Integer> entry : sortedSkuQuantities.entrySet()) {
            Long skuId = entry.getKey();
            int requestedQty = entry.getValue();

            SkuInventory sku = skuInventoryRepository.findBySkuIdForUpdate(skuId)
                    .orElseThrow(() -> new ResourceNotFoundException("SKU not found: " + skuId));

            if (sku.getAvailableQuantity() < requestedQty) {
                throw new InsufficientStockException(String.format(
                        "Insufficient stock for SKU %s (%s): requested %d, available %d",
                        sku.getSkuCode(), sku.getProductName(), requestedQty, sku.getAvailableQuantity()
                ));
            }

            sku.setAvailableQuantity(sku.getAvailableQuantity() - requestedQty);
            sku.setReservedQuantity(sku.getReservedQuantity() + requestedQty);
            skuInventoryRepository.save(sku);
            lockedSkus.put(skuId, sku);
        }
        return lockedSkus;
    }

    /**
     * Releases previously reserved stock when an unpaid order is cancelled.
     */
    @Transactional
    public void releaseStock(List<OrderItem> items) {
        if (items == null || items.isEmpty()) {
            return;
        }
        TreeMap<Long, Integer> sortedToRelease = new TreeMap<>();
        for (OrderItem item : items) {
            sortedToRelease.merge(item.getSkuId(), item.getQuantity(), Integer::sum);
        }
        for (Map.Entry<Long, Integer> entry : sortedToRelease.entrySet()) {
            SkuInventory sku = skuInventoryRepository.findBySkuIdForUpdate(entry.getKey())
                    .orElseThrow(() -> new ResourceNotFoundException("SKU not found while releasing stock: " + entry.getKey()));
            int qty = entry.getValue();
            sku.setAvailableQuantity(sku.getAvailableQuantity() + qty);
            sku.setReservedQuantity(Math.max(0, sku.getReservedQuantity() - qty));
            skuInventoryRepository.save(sku);
        }
    }
}
