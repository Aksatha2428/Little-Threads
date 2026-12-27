package com.kidswear.catalog.service;

import com.kidswear.catalog.dto.ProductRequest;
import com.kidswear.catalog.entity.Category;
import com.kidswear.catalog.entity.Product;
import com.kidswear.catalog.repository.CategoryRepository;
import com.kidswear.catalog.repository.ProductRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private ProductService productService;

    @Test
    void getProductsAppliesFilterPriority() {
        Category cat = new Category("Tees", "tees", "");
        Product p = new Product(cat, "Dino Tee", "", "LT", "Cotton", "BOYS");

        when(productRepository.findByNameContainingIgnoreCaseAndIsActiveTrue("dino")).thenReturn(List.of(p));
        when(productRepository.findByCategoryIdAndIsActiveTrue(1L)).thenReturn(List.of(p));
        when(productRepository.findByGenderGroupIgnoreCaseAndIsActiveTrue("BOYS")).thenReturn(List.of(p));
        when(productRepository.findByIsActiveTrue()).thenReturn(List.of(p));

        assertEquals(1, productService.getProducts(1L, "BOYS", " dino ").size());
        verify(productRepository).findByNameContainingIgnoreCaseAndIsActiveTrue("dino");

        assertEquals(1, productService.getProducts(1L, "BOYS", "").size());
        verify(productRepository).findByCategoryIdAndIsActiveTrue(1L);

        assertEquals(1, productService.getProducts(null, "BOYS", null).size());
        verify(productRepository).findByGenderGroupIgnoreCaseAndIsActiveTrue("BOYS");

        assertEquals(1, productService.getProducts(null, null, null).size());
        verify(productRepository).findByIsActiveTrue();
    }

    @Test
    void createUpdateAndSoftDeleteWork() {
        Category cat = new Category("Tees", "tees", "");
        ProductRequest req = new ProductRequest(1L, "Dino Tee", "Soft", "LT", "Cotton", "BOYS", null);

        when(categoryRepository.findById(1L)).thenReturn(Optional.of(cat));
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        Product created = productService.createProduct(req);
        assertEquals("Dino Tee", created.getName());
        assertEquals(Boolean.TRUE, created.getIsActive());

        when(productRepository.findById(5L)).thenReturn(Optional.of(created));
        productService.deleteProduct(5L);
        assertFalse(created.getIsActive());

        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class,
                () -> productService.createProduct(new ProductRequest(99L, "X", "", "", "", "UNISEX", true)));
    }
}

