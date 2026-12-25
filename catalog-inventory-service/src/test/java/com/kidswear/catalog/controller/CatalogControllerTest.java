package com.kidswear.catalog.controller;

import com.kidswear.catalog.entity.Category;
import com.kidswear.catalog.service.CategoryService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CatalogController.class)
class CatalogControllerTest {

    @Autowired
    private MockMvc mockMvc;

    // Mock CategoryService so @WebMvcTest can load CatalogController without a PostgreSQL database
    @MockitoBean
    private CategoryService categoryService;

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

    // Verify that GET /api/v1/products returns 200 OK with the active products placeholder message
    @Test
    void getAllProductsReturnsOk() throws Exception {
        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk())
                .andExpect(content().string("List of all active products"));
    }

    // Verify that GET /api/v1/products/5 returns 200 OK with the details message for product #5
    @Test
    void getProductByIdReturnsOk() throws Exception {
        mockMvc.perform(get("/api/v1/products/5"))
                .andExpect(status().isOk())
                .andExpect(content().string("Details for product #5"));
    }
}
