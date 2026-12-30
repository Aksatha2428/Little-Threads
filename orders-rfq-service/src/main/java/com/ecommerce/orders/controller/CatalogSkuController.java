package com.ecommerce.orders.controller;

import com.ecommerce.orders.dto.response.SkuInventoryResponse;
import com.ecommerce.orders.mapper.OrderMapper;
import com.ecommerce.orders.service.InventoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping({"/api/orders/catalog", "/orders/catalog"})
@Tag(name = "SKU Catalog & Live Stock", description = "View children's wear SKUs, retail/B2B pricing, and real-time available/reserved stock")
public class CatalogSkuController {

    private final InventoryService inventoryService;
    private final OrderMapper orderMapper;

    public CatalogSkuController(InventoryService inventoryService, OrderMapper orderMapper) {
        this.inventoryService = inventoryService;
        this.orderMapper = orderMapper;
    }

    @GetMapping("/skus")
    @Operation(summary = "List all available SKUs with retail/B2B pricing and stock counts")
    public ResponseEntity<List<SkuInventoryResponse>> listSkus() {
        List<SkuInventoryResponse> skus = inventoryService.listAllSkus().stream()
                .map(orderMapper::toSkuInventoryResponse)
                .toList();
        return ResponseEntity.ok(skus);
    }
}
