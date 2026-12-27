package com.kidswear.catalog.controller;

import com.kidswear.catalog.entity.Cart;
import com.kidswear.catalog.entity.Category;
import com.kidswear.catalog.entity.Inventory;
import com.kidswear.catalog.entity.Product;
import com.kidswear.catalog.entity.ProductVariant;
import com.kidswear.catalog.service.CartService;
import com.kidswear.catalog.service.CategoryService;
import com.kidswear.catalog.service.InventoryService;
import com.kidswear.catalog.service.ProductService;
import com.kidswear.catalog.service.ProductVariantService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CatalogController.class)
class CatalogControllerTest {

    @Autowired
    private MockMvc mockMvc;

    // Mock Floor 2 services so @WebMvcTest can load CatalogController without a PostgreSQL database
    @MockitoBean
    private CategoryService categoryService;

    @MockitoBean
    private ProductService productService;

    @MockitoBean
    private ProductVariantService productVariantService;

    @MockitoBean
    private InventoryService inventoryService;

    @MockitoBean
    private CartService cartService;

    // Verify that GET /api/v1/categories returns 200 OK and JSON with the stubbed category
    @Test
    void getAllCategoriesReturnsOk() throws Exception {
        when(categoryService.getAllCategories())
                .thenReturn(List.of(new Category("T-Shirts", "t-shirts", "Cotton tees")));

        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("T-Shirts"))
                .andExpect(jsonPath("$[0].slug").value("t-shirts"));
    }

    // Verify that GET /api/v1/products returns 200 OK and JSON with the stubbed product
    @Test
    void getAllProductsReturnsOk() throws Exception {
        Category category = new Category("T-Shirts", "t-shirts", "Cotton tees");
        Product product = new Product(category, "Cotton Dino Tee", "Soft dino tee", "Little-Threads", "100% Cotton", "BOYS");

        when(productService.getProducts(null, null, null))
                .thenReturn(List.of(product));

        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Cotton Dino Tee"));
    }

    // Verify that GET /api/v1/products/5 returns 200 OK and JSON with the stubbed product name
    @Test
    void getProductByIdReturnsOk() throws Exception {
        Category category = new Category("T-Shirts", "t-shirts", "Cotton tees");
        Product product = new Product(category, "Cotton Dino Tee", "Soft dino tee", "Little-Threads", "100% Cotton", "BOYS");

        when(productService.getProductById(5L))
                .thenReturn(product);

        mockMvc.perform(get("/api/v1/products/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Cotton Dino Tee"));
    }

    // Verify that GET /api/v1/products/5/variants returns 200 OK and JSON with the stubbed variant SKU
    @Test
    void getVariantsByProductReturnsOk() throws Exception {
        Category category = new Category("T-Shirts", "t-shirts", "Cotton tees");
        Product product = new Product(category, "Cotton Dino Tee", "Soft dino tee", "Little-Threads", "100% Cotton", "BOYS");
        ProductVariant variant = new ProductVariant(
                product,
                "DINO-BLU-4-5Y",
                "4-5Y",
                "Blue",
                new BigDecimal("19.99"),
                new BigDecimal("14.99"),
                10,
                "https://example.com/dino-blue.jpg"
        );

        when(productVariantService.getVariantsByProductId(5L))
                .thenReturn(List.of(variant));

        mockMvc.perform(get("/api/v1/products/5/variants"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].sku").value("DINO-BLU-4-5Y"))
                .andExpect(jsonPath("$[0].size").value("4-5Y"))
                .andExpect(jsonPath("$[0].color").value("Blue"));
    }

    // Verify that GET /api/v1/admin/inventory/low-stock returns 200 OK and JSON with low-stock items
    @Test
    void getLowStockInventoryReturnsOk() throws Exception {
        Category category = new Category("T-Shirts", "t-shirts", "Cotton tees");
        Product product = new Product(category, "Cotton Dino Tee", "Soft dino tee", "Little-Threads", "100% Cotton", "BOYS");
        ProductVariant variant = new ProductVariant(
                product,
                "DINO-BLU-4-5Y",
                "4-5Y",
                "Blue",
                new BigDecimal("19.99"),
                new BigDecimal("14.99"),
                10,
                "https://example.com/dino-blue.jpg"
        );
        Inventory lowStock = new Inventory(variant, 3, 1, 5);

        when(inventoryService.getLowStockItems())
                .thenReturn(List.of(lowStock));

        mockMvc.perform(get("/api/v1/admin/inventory/low-stock"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].availableQuantity").value(3))
                .andExpect(jsonPath("$[0].lowStockThreshold").value(5));
    }

    // Verify that GET /api/v1/cart returns 200 OK and JSON with the user's cart
    @Test
    void getCartReturnsOk() throws Exception {
        Cart cart = new Cart("user-123");

        when(cartService.getCart("user-123"))
                .thenReturn(cart);

        mockMvc.perform(get("/api/v1/cart").header("X-User-Id", "user-123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value("user-123"));
    }
}
