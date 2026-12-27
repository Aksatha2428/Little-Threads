package com.kidswear.catalog.controller;

import com.kidswear.catalog.dto.CategoryRequest;
import com.kidswear.catalog.dto.InventoryRequest;
import com.kidswear.catalog.dto.ProductRequest;
import com.kidswear.catalog.dto.ProductVariantRequest;
import com.kidswear.catalog.entity.Category;
import com.kidswear.catalog.entity.Inventory;
import com.kidswear.catalog.entity.Product;
import com.kidswear.catalog.entity.ProductVariant;
import com.kidswear.catalog.service.CategoryService;
import com.kidswear.catalog.service.InventoryService;
import com.kidswear.catalog.service.ProductService;
import com.kidswear.catalog.service.ProductVariantService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class CatalogController {

    private final CategoryService categoryService;
    private final ProductService productService;
    private final ProductVariantService productVariantService;
    private final InventoryService inventoryService;

    // Constructor injection: Floor 1 (Controller) delegates business logic to Floor 2 (Services).
    public CatalogController(
            CategoryService categoryService,
            ProductService productService,
            ProductVariantService productVariantService,
            InventoryService inventoryService) {
        this.categoryService = categoryService;
        this.productService = productService;
        this.productVariantService = productVariantService;
        this.inventoryService = inventoryService;
    }

    // =========================================================================
    // 1. Storefront — Categories (Public)
    // =========================================================================

    // Fetch all kids wear categories from Floor 2 (CategoryService) and return 200 OK
    @GetMapping("/categories")
    public ResponseEntity<List<Category>> getAllCategories() {
        return ResponseEntity.ok(categoryService.getAllCategories());
    }

    // Fetch a single category by its ID from CategoryService and return 200 OK
    @GetMapping("/categories/{id}")
    public ResponseEntity<Category> getCategoryById(@PathVariable Long id) {
        return ResponseEntity.ok(categoryService.getCategoryById(id));
    }

    // =========================================================================
    // 2. Storefront — Products & Variants (Public)
    // =========================================================================

    // @RequestParam(required = false) makes query filters optional (e.g., ?categoryId=1&genderGroup=BOYS&search=dino).
    // Floor 1 delegates filtering to Floor 2 (ProductService) and returns 200 OK.
    @GetMapping("/products")
    public ResponseEntity<List<Product>> getAllProducts(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String genderGroup,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(productService.getProducts(categoryId, genderGroup, search));
    }

    // Fetch details for a single parent product by its ID from ProductService and return 200 OK
    @GetMapping("/products/{id}")
    public ResponseEntity<Product> getProductById(@PathVariable Long id) {
        return ResponseEntity.ok(productService.getProductById(id));
    }

    // Fetch all size and color variants belonging to a product via ProductVariantService (200 OK)
    @GetMapping("/products/{productId}/variants")
    public ResponseEntity<List<ProductVariant>> getVariantsByProduct(@PathVariable Long productId) {
        return ResponseEntity.ok(productVariantService.getVariantsByProductId(productId));
    }

    // Fetch pricing and stock details for a specific variant SKU via ProductVariantService (200 OK)
    @GetMapping("/variants/{variantId}")
    public ResponseEntity<ProductVariant> getVariantById(@PathVariable Long variantId) {
        return ResponseEntity.ok(productVariantService.getVariantById(variantId));
    }

    // =========================================================================
    // 3. Shopping Cart (Private — Customer)
    // =========================================================================

    // Fetch all items in the logged-in customer's shopping cart
    @GetMapping("/cart")
    public String getCart() {
        return "Your shopping cart items";
    }

    // Add a product variant to the customer's shopping cart
    @PostMapping("/cart/items")
    public String addCartItem() {
        return "Added item to cart";
    }

    // Update the quantity of a specific item in the shopping cart
    @PutMapping("/cart/items/{itemId}")
    public String updateCartItem(@PathVariable Long itemId) {
        return "Updated quantity for cart item #" + itemId;
    }

    // Remove a specific item from the shopping cart
    @DeleteMapping("/cart/items/{itemId}")
    public String removeCartItem(@PathVariable Long itemId) {
        return "Removed cart item #" + itemId;
    }

    // Remove all items from the customer's shopping cart
    @DeleteMapping("/cart")
    public String clearCart() {
        return "Cleared entire shopping cart";
    }

    // =========================================================================
    // 4. Admin — Categories (Private — ADMIN)
    // =========================================================================

    // Create a new clothing category using the request DTO and return 201 Created
    @PostMapping("/admin/categories")
    public ResponseEntity<Category> createCategory(@RequestBody CategoryRequest request) {
        Category created = categoryService.createCategory(
                request.name(),
                request.slug(),
                request.description()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    // Update an existing category by its ID and return 200 OK
    @PutMapping("/admin/categories/{id}")
    public ResponseEntity<Category> updateCategory(
            @PathVariable Long id,
            @RequestBody CategoryRequest request) {
        Category updated = categoryService.updateCategory(
                id,
                request.name(),
                request.slug(),
                request.description()
        );
        return ResponseEntity.ok(updated);
    }

    // Delete a category by its ID and return 204 No Content
    @DeleteMapping("/admin/categories/{id}")
    public ResponseEntity<Void> deleteCategory(@PathVariable Long id) {
        categoryService.deleteCategory(id);
        return ResponseEntity.noContent().build();
    }

    // =========================================================================
    // 5. Admin — Products (Private — ADMIN)
    // =========================================================================

    // Create a new parent clothing product via ProductService and return 201 Created
    @PostMapping("/admin/products")
    public ResponseEntity<Product> createProduct(@RequestBody ProductRequest request) {
        Product created = productService.createProduct(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    // Update an existing parent product by its ID via ProductService and return 200 OK
    @PutMapping("/admin/products/{id}")
    public ResponseEntity<Product> updateProduct(
            @PathVariable Long id,
            @RequestBody ProductRequest request) {
        return ResponseEntity.ok(productService.updateProduct(id, request));
    }

    // Soft-delete a parent product by its ID via ProductService and return 204 No Content
    @DeleteMapping("/admin/products/{id}")
    public ResponseEntity<Void> deleteProduct(@PathVariable Long id) {
        productService.deleteProduct(id);
        return ResponseEntity.noContent().build();
    }

    // =========================================================================
    // 6. Admin — Product Variants (Private — ADMIN)
    // =========================================================================

    // Add a new size/color variant SKU to an existing product and return 201 Created
    @PostMapping("/admin/products/{productId}/variants")
    public ResponseEntity<ProductVariant> createVariant(
            @PathVariable Long productId,
            @RequestBody ProductVariantRequest request) {
        ProductVariant created = productVariantService.createVariant(productId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    // Update an existing variant SKU by its ID and return 200 OK
    @PutMapping("/admin/variants/{variantId}")
    public ResponseEntity<ProductVariant> updateVariant(
            @PathVariable Long variantId,
            @RequestBody ProductVariantRequest request) {
        return ResponseEntity.ok(productVariantService.updateVariant(variantId, request));
    }

    // Delete a variant SKU by its ID and return 204 No Content
    @DeleteMapping("/admin/variants/{variantId}")
    public ResponseEntity<Void> deleteVariant(@PathVariable Long variantId) {
        productVariantService.deleteVariant(variantId);
        return ResponseEntity.noContent().build();
    }

    // =========================================================================
    // 7. Admin — Inventory / Stock (Private — ADMIN)
    // =========================================================================

    // View available and reserved stock for a specific variant via InventoryService (200 OK)
    @GetMapping("/admin/inventory/{variantId}")
    public ResponseEntity<Inventory> getInventory(@PathVariable Long variantId) {
        return ResponseEntity.ok(inventoryService.getInventoryByVariantId(variantId));
    }

    // Update available stock quantity for a specific variant via InventoryService (200 OK)
    @PutMapping("/admin/inventory/{variantId}")
    public ResponseEntity<Inventory> updateInventory(
            @PathVariable Long variantId,
            @RequestBody InventoryRequest request) {
        return ResponseEntity.ok(inventoryService.updateStock(variantId, request));
    }

    // List all variants whose stock is at or below the low-stock threshold (200 OK)
    @GetMapping("/admin/inventory/low-stock")
    public ResponseEntity<List<Inventory>> getLowStockVariants() {
        return ResponseEntity.ok(inventoryService.getLowStockItems());
    }
}
