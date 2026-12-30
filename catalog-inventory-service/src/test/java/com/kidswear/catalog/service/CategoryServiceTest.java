package com.kidswear.catalog.service;

import com.kidswear.catalog.entity.Category;
import com.kidswear.catalog.repository.CategoryRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private CategoryService categoryService;

    @Test
    void getAllAndByIdWork() {
        Category cat = new Category("T-Shirts", "t-shirts", "Cotton tees");
        when(categoryRepository.findAll()).thenReturn(List.of(cat));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(cat));
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertEquals(1, categoryService.getAllCategories().size());
        assertEquals("t-shirts", categoryService.getCategoryById(1L).getSlug());
        assertThrows(IllegalArgumentException.class, () -> categoryService.getCategoryById(99L));
    }

    @Test
    void createRejectsDuplicateNameAndSlug() {
        when(categoryRepository.existsByNameIgnoreCase("T-Shirts")).thenReturn(true);
        assertThrows(IllegalArgumentException.class,
                () -> categoryService.createCategory("T-Shirts", "t-shirts", "Desc"));

        when(categoryRepository.existsByNameIgnoreCase("Dresses")).thenReturn(false);
        when(categoryRepository.existsBySlug("dresses")).thenReturn(true);
        assertThrows(IllegalArgumentException.class,
                () -> categoryService.createCategory("Dresses", "dresses", "Desc"));

        when(categoryRepository.existsBySlug("new-slug")).thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenAnswer(inv -> inv.getArgument(0));

        Category saved = categoryService.createCategory("Dresses", "new-slug", "Desc");
        assertEquals("Dresses", saved.getName());
    }

    @Test
    void updateAndDeleteWork() {
        Category existing = new Category("Old", "old", "Old desc");
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(categoryRepository.existsByNameIgnoreCase("New")).thenReturn(false);
        when(categoryRepository.existsBySlug("new")).thenReturn(false);
        when(categoryRepository.save(existing)).thenReturn(existing);

        Category updated = categoryService.updateCategory(1L, "New", "new", "New desc");
        assertEquals("New", updated.getName());

        when(categoryRepository.existsById(1L)).thenReturn(true);
        categoryService.deleteCategory(1L);
        verify(categoryRepository).deleteById(1L);

        when(categoryRepository.existsById(2L)).thenReturn(false);
        assertThrows(IllegalArgumentException.class, () -> categoryService.deleteCategory(2L));
    }
}

