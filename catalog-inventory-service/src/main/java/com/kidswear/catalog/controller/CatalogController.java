package com.kidswear.catalog.controller;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class CatalogController {

    // =========================================================================
    // 1. Storefront — Categories (Public)
    // =========================================================================

    // Fetch all kids wear categories for storefront browsing
    @GetMapping("/categories")
    public String getAllCategories() {
        return "List of all categories";
    }

    // Fetch details for a single category by its ID
    @GetMapping("/categories/{id}")
    public String getCategoryById(@PathVariable Long id) {
        return "Details for category #" + id;
    }

    // =========================================================================
    // 2. Storefront — Products & Variants (Public)
    // =========================================================================

    // Fetch all active kids wear products
    @GetMapping("/products")
    public String getAllProducts() {
        return "List of all active products";
    }

    // Fetch details for a single parent product by its ID
    @GetMapping("/products/{id}")
    public String getProductById(@PathVariable Long id) {
        return "Details for product #" + id;
    }

    // Fetch all size and color variants belonging to a product
    @GetMapping("/products/{productId}/variants")
    public String getVariantsByProduct(@PathVariable Long productId) {
        return "List of variants for product #" + productId;
    }

    // Fetch pricing and stock details for a specific variant SKU
    @GetMapping("/variants/{variantId}")
    public String getVariantById(@PathVariable Long variantId) {
        return "Details and stock for variant #" + variantId;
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

    // Create a new clothing category
    @PostMapping("/admin/categories")
    public String createCategory() {
        return "Admin created a new category";
    }

    // Update an existing category by its ID
    @PutMapping("/admin/categories/{id}")
    public String updateCategory(@PathVariable Long id) {
        return "Admin updated category #" + id;
    }

    // Delete a category by its ID
    @DeleteMapping("/admin/categories/{id}")
    public String deleteCategory(@PathVariable Long id) {
        return "Admin deleted category #" + id;
    }

    // =========================================================================
    // 5. Admin — Products (Private — ADMIN)
    // =========================================================================

    // Create a new parent clothing product
    @PostMapping("/admin/products")
    public String createProduct() {
        return "Admin created a new product";
    }

    // Update an existing parent product by its ID
    @PutMapping("/admin/products/{id}")
    public String updateProduct(@PathVariable Long id) {
        return "Admin updated product #" + id;
    }

    // Delete a parent product by its ID
    @DeleteMapping("/admin/products/{id}")
    public String deleteProduct(@PathVariable Long id) {
        return "Admin deleted product #" + id;
    }

    // =========================================================================
    // 6. Admin — Product Variants (Private — ADMIN)
    // =========================================================================

    // Add a new size/color variant SKU to an existing product
    @PostMapping("/admin/products/{productId}/variants")
    public String createVariant(@PathVariable Long productId) {
        return "Admin added new variant to product #" + productId;
    }

    // Update an existing variant SKU by its ID
    @PutMapping("/admin/variants/{variantId}")
    public String updateVariant(@PathVariable Long variantId) {
        return "Admin updated variant #" + variantId;
    }

    // Delete a variant SKU by its ID
    @DeleteMapping("/admin/variants/{variantId}")
    public String deleteVariant(@PathVariable Long variantId) {
        return "Admin deleted variant #" + variantId;
    }

    // =========================================================================
    // 7. Admin — Inventory / Stock (Private — ADMIN)
    // =========================================================================

    // View available and reserved stock for a specific variant
    @GetMapping("/admin/inventory/{variantId}")
    public String getInventory(@PathVariable Long variantId) {
        return "Stock details for variant #" + variantId;
    }

    // Update available stock quantity for a specific variant
    @PutMapping("/admin/inventory/{variantId}")
    public String updateInventory(@PathVariable Long variantId) {
        return "Admin updated stock for variant #" + variantId;
    }

    // List all variants whose stock is at or below the low-stock threshold
    @GetMapping("/admin/inventory/low-stock")
    public String getLowStockVariants() {
        return "List of low stock variants";
    }
}
