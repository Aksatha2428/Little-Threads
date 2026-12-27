package com.kidswear.catalog.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kidswear.catalog.dto.CartItemRequest;
import com.kidswear.catalog.dto.CategoryRequest;
import com.kidswear.catalog.dto.InventoryRequest;
import com.kidswear.catalog.dto.ProductRequest;
import com.kidswear.catalog.dto.ProductVariantRequest;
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
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CatalogController.class)
class CatalogControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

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

    private Product sampleProduct() {
        Category category = new Category("T-Shirts", "t-shirts", "Cotton tees");
        return new Product(category, "Cotton Dino Tee", "Soft dino tee", "Little-Threads", "100% Cotton", "BOYS");
    }

    private ProductVariant sampleVariant() {
        return new ProductVariant(
                sampleProduct(),
                "DINO-BLU-4-5Y",
                "4-5Y",
                "Blue",
                new BigDecimal("499.00"),
                new BigDecimal("349.00"),
                10,
                "https://example.com/dino-blue.jpg"
        );
    }

    // ---- Categories ----

    @Test
    void getAllCategoriesReturnsOk() throws Exception {
        when(categoryService.getAllCategories())
                .thenReturn(List.of(new Category("T-Shirts", "t-shirts", "Cotton tees")));

        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("T-Shirts"))
                .andExpect(jsonPath("$[0].slug").value("t-shirts"));
    }

    @Test
    void getCategoryByIdReturnsOkAndNotFound() throws Exception {
        when(categoryService.getCategoryById(1L))
                .thenReturn(new Category("T-Shirts", "t-shirts", "Cotton tees"));
        when(categoryService.getCategoryById(99L))
                .thenThrow(new IllegalArgumentException("Category not found with id: 99"));

        mockMvc.perform(get("/api/v1/categories/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("T-Shirts"));

        mockMvc.perform(get("/api/v1/categories/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"));
    }

    @Test
    void adminCategoryCrudReturnsExpectedStatuses() throws Exception {
        Category cat = new Category("Dresses", "dresses", "Summer dresses");
        CategoryRequest req = new CategoryRequest("Dresses", "dresses", "Summer dresses");

        when(categoryService.createCategory("Dresses", "dresses", "Summer dresses")).thenReturn(cat);
        when(categoryService.updateCategory(1L, "Dresses", "dresses", "Summer dresses")).thenReturn(cat);
        doNothing().when(categoryService).deleteCategory(1L);

        mockMvc.perform(post("/api/v1/admin/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.slug").value("dresses"));

        mockMvc.perform(put("/api/v1/admin/categories/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Dresses"));

        mockMvc.perform(delete("/api/v1/admin/categories/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void duplicateCategoryReturnsBadRequest() throws Exception {
        CategoryRequest req = new CategoryRequest("T-Shirts", "t-shirts", "Dup");
        when(categoryService.createCategory("T-Shirts", "t-shirts", "Dup"))
                .thenThrow(new IllegalArgumentException("Category already exists with slug: t-shirts"));

        mockMvc.perform(post("/api/v1/admin/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    // ---- Products ----

    @Test
    void getAllProductsReturnsOk() throws Exception {
        when(productService.getProducts(null, null, null))
                .thenReturn(List.of(sampleProduct()));

        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Cotton Dino Tee"));
    }

    @Test
    void getProductsWithFiltersReturnsOk() throws Exception {
        when(productService.getProducts(1L, "BOYS", "dino"))
                .thenReturn(List.of(sampleProduct()));

        mockMvc.perform(get("/api/v1/products")
                        .param("categoryId", "1")
                        .param("genderGroup", "BOYS")
                        .param("search", "dino"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].genderGroup").value("BOYS"));
    }

    @Test
    void getProductByIdReturnsOk() throws Exception {
        when(productService.getProductById(5L)).thenReturn(sampleProduct());

        mockMvc.perform(get("/api/v1/products/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Cotton Dino Tee"));
    }

    @Test
    void adminProductCrudReturnsExpectedStatuses() throws Exception {
        ProductRequest req = new ProductRequest(1L, "Cotton Dino Tee", "Soft tee", "Little-Threads", "Cotton", "BOYS", true);
        when(productService.createProduct(any(ProductRequest.class))).thenReturn(sampleProduct());
        when(productService.updateProduct(eq(5L), any(ProductRequest.class))).thenReturn(sampleProduct());
        doNothing().when(productService).deleteProduct(5L);

        mockMvc.perform(post("/api/v1/admin/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Cotton Dino Tee"));

        mockMvc.perform(put("/api/v1/admin/products/5")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/v1/admin/products/5"))
                .andExpect(status().isNoContent());
    }

    // ---- Variants ----

    @Test
    void getVariantsByProductReturnsOk() throws Exception {
        when(productVariantService.getVariantsByProductId(5L))
                .thenReturn(List.of(sampleVariant()));

        mockMvc.perform(get("/api/v1/products/5/variants"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].sku").value("DINO-BLU-4-5Y"))
                .andExpect(jsonPath("$[0].size").value("4-5Y"))
                .andExpect(jsonPath("$[0].color").value("Blue"));
    }

    @Test
    void variantReadAndAdminCrudReturnExpectedStatuses() throws Exception {
        ProductVariant variant = sampleVariant();
        ProductVariantRequest req = new ProductVariantRequest(
                5L, "DINO-BLU-4-5Y", "4-5Y", "Blue",
                new BigDecimal("499.00"), new BigDecimal("349.00"), 10, null);

        when(productVariantService.getVariantById(10L)).thenReturn(variant);
        when(productVariantService.createVariant(eq(5L), any(ProductVariantRequest.class))).thenReturn(variant);
        when(productVariantService.updateVariant(eq(10L), any(ProductVariantRequest.class))).thenReturn(variant);
        doNothing().when(productVariantService).deleteVariant(10L);

        mockMvc.perform(get("/api/v1/variants/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sku").value("DINO-BLU-4-5Y"));

        mockMvc.perform(post("/api/v1/admin/products/5/variants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sku").value("DINO-BLU-4-5Y"));

        mockMvc.perform(put("/api/v1/admin/variants/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/v1/admin/variants/10"))
                .andExpect(status().isNoContent());
    }

    // ---- Inventory ----

    @Test
    void getLowStockInventoryReturnsOk() throws Exception {
        Inventory lowStock = new Inventory(sampleVariant(), 3, 1, 5);
        when(inventoryService.getLowStockItems()).thenReturn(List.of(lowStock));

        mockMvc.perform(get("/api/v1/admin/inventory/low-stock"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].availableQuantity").value(3))
                .andExpect(jsonPath("$[0].lowStockThreshold").value(5));
    }

    @Test
    void getAndUpdateInventoryReturnExpectedStatuses() throws Exception {
        Inventory inv = new Inventory(sampleVariant(), 25, 2, 5);
        InventoryRequest req = new InventoryRequest(25, 2, 5);

        when(inventoryService.getInventoryByVariantId(10L)).thenReturn(inv);
        when(inventoryService.updateStock(eq(10L), any(InventoryRequest.class))).thenReturn(inv);

        mockMvc.perform(get("/api/v1/admin/inventory/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableQuantity").value(25));

        mockMvc.perform(put("/api/v1/admin/inventory/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableQuantity").value(25));
    }

    // ---- Cart ----

    @Test
    void getCartReturnsOk() throws Exception {
        Cart cart = new Cart("user-123");
        when(cartService.getCart("user-123")).thenReturn(cart);

        mockMvc.perform(get("/api/v1/cart").header("X-User-Id", "user-123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value("user-123"));
    }

    @Test
    void cartMutationsReturnExpectedStatuses() throws Exception {
        Cart cart = new Cart("user-123");
        CartItemRequest req = new CartItemRequest(10L, 2);

        when(cartService.addItem(eq("user-123"), any(CartItemRequest.class))).thenReturn(cart);
        when(cartService.updateItemQuantity("user-123", 1L, 2)).thenReturn(cart);
        when(cartService.removeItem("user-123", 1L)).thenReturn(cart);
        doNothing().when(cartService).clearCart("user-123");

        mockMvc.perform(post("/api/v1/cart/items")
                        .header("X-User-Id", "user-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value("user-123"));

        mockMvc.perform(put("/api/v1/cart/items/1")
                        .header("X-User-Id", "user-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/v1/cart/items/1").header("X-User-Id", "user-123"))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/v1/cart").header("X-User-Id", "user-123"))
                .andExpect(status().isNoContent());

        doThrow(new IllegalArgumentException("Insufficient stock for variant id: 10"))
                .when(cartService).addItem(eq("user-123"), any(CartItemRequest.class));

        mockMvc.perform(post("/api/v1/cart/items")
                        .header("X-User-Id", "user-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Insufficient stock for variant id: 10"));
    }
}
