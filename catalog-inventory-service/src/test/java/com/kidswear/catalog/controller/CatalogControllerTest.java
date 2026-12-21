package com.kidswear.catalog.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CatalogController.class)
class CatalogControllerTest {

    @Autowired
    private MockMvc mockMvc;

    // Verify that GET /api/v1/categories returns 200 OK with the categories placeholder message
    @Test
    void getAllCategoriesReturnsOk() throws Exception {
        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(content().string("List of all categories"));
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
