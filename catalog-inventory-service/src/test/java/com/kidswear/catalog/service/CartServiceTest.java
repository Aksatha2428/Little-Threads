package com.kidswear.catalog.service;

import com.kidswear.catalog.dto.CartItemRequest;
import com.kidswear.catalog.entity.Cart;
import com.kidswear.catalog.entity.CartItem;
import com.kidswear.catalog.entity.Inventory;
import com.kidswear.catalog.entity.ProductVariant;
import com.kidswear.catalog.repository.CartItemRepository;
import com.kidswear.catalog.repository.CartRepository;
import com.kidswear.catalog.repository.InventoryRepository;
import com.kidswear.catalog.repository.ProductVariantRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    @Mock
    private CartRepository cartRepository;

    @Mock
    private CartItemRepository cartItemRepository;

    @Mock
    private ProductVariantRepository productVariantRepository;

    @Mock
    private InventoryRepository inventoryRepository;

    @InjectMocks
    private CartService cartService;

    @Test
    void addItemChecksStockAndIncrementsCart() {
        Cart cart = new Cart("user-1");
        cart.setId(1L);
        ProductVariant variant = new ProductVariant();
        variant.setId(10L);
        Inventory inv = new Inventory(variant, 5, 0, 2);

        when(cartRepository.findByUserId("user-1")).thenReturn(Optional.of(cart));
        when(productVariantRepository.findById(10L)).thenReturn(Optional.of(variant));
        when(cartItemRepository.findByCartIdAndVariantId(1L, 10L)).thenReturn(Optional.empty());
        when(inventoryRepository.findByVariantId(10L)).thenReturn(Optional.of(inv));
        when(cartRepository.save(cart)).thenReturn(cart);

        Cart updated = cartService.addItem("user-1", new CartItemRequest(10L, 3));
        assertEquals(1, updated.getItems().size());
        assertEquals(3, updated.getItems().get(0).getQuantity());

        assertThrows(IllegalArgumentException.class,
                () -> cartService.addItem("user-1", new CartItemRequest(10L, 6)));
        assertThrows(IllegalArgumentException.class,
                () -> cartService.addItem("user-1", new CartItemRequest(10L, 0)));
    }

    @Test
    void updateAndClearVerifyOwnership() {
        Cart otherCart = new Cart("user-2");
        ProductVariant variant = new ProductVariant();
        variant.setId(10L);
        CartItem foreignItem = new CartItem(otherCart, variant, 1);

        when(cartItemRepository.findById(7L)).thenReturn(Optional.of(foreignItem));
        assertThrows(IllegalArgumentException.class,
                () -> cartService.updateItemQuantity("user-1", 7L, 2));

        Cart myCart = new Cart("user-1");
        myCart.setId(2L);
        when(cartRepository.findByUserId("user-1")).thenReturn(Optional.of(myCart));
        cartService.clearCart("user-1");
        verify(cartItemRepository).deleteByCartId(2L);
    }
}
