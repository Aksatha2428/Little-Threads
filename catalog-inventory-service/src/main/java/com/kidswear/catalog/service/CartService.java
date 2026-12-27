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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// @Service marks this class as the business logic layer for shopping cart operations.
@Service
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductVariantRepository productVariantRepository;
    private final InventoryRepository inventoryRepository;

    public CartService(
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            ProductVariantRepository productVariantRepository,
            InventoryRepository inventoryRepository) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.productVariantRepository = productVariantRepository;
        this.inventoryRepository = inventoryRepository;
    }

    @Transactional
    public Cart getCart(String userId) {
        return cartRepository.findByUserId(userId)
                .orElseGet(() -> cartRepository.save(new Cart(userId)));
    }

    @Transactional
    public Cart addItem(String userId, CartItemRequest request) {
        if (request.quantity() == null || request.quantity() <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero");
        }

        Cart cart = getCart(userId);
        ProductVariant variant = productVariantRepository.findById(request.variantId())
                .orElseThrow(() -> new IllegalArgumentException("Product variant not found with id: " + request.variantId()));

        Optional<CartItem> existingItemOpt = cartItemRepository.findByCartIdAndVariantId(cart.getId(), variant.getId());
        int newTotalQuantity = existingItemOpt.map(CartItem::getQuantity).orElse(0) + request.quantity();

        checkAvailableStock(variant.getId(), newTotalQuantity);

        if (existingItemOpt.isPresent()) {
            CartItem existingItem = existingItemOpt.get();
            existingItem.setQuantity(newTotalQuantity);
            cartItemRepository.save(existingItem);
        } else {
            CartItem newItem = new CartItem(cart, variant, newTotalQuantity);
            cart.getItems().add(newItem);
            cartItemRepository.save(newItem);
        }

        return cartRepository.save(cart);
    }

    @Transactional
    public Cart updateItemQuantity(String userId, Long itemId, Integer quantity) {
        if (quantity == null || quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero");
        }

        CartItem item = findOwnedCartItem(userId, itemId);
        checkAvailableStock(item.getVariant().getId(), quantity);

        item.setQuantity(quantity);
        cartItemRepository.save(item);
        return cartRepository.save(item.getCart());
    }

    @Transactional
    public Cart removeItem(String userId, Long itemId) {
        CartItem item = findOwnedCartItem(userId, itemId);
        Cart cart = item.getCart();
        cart.getItems().remove(item);
        cartItemRepository.delete(item);
        return cartRepository.save(cart);
    }

    @Transactional
    public void clearCart(String userId) {
        Cart cart = getCart(userId);
        cart.getItems().clear();
        cartItemRepository.deleteByCartId(cart.getId());
        cartRepository.save(cart);
    }

    private CartItem findOwnedCartItem(String userId, Long itemId) {
        CartItem item = cartItemRepository.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Cart item not found with id: " + itemId));

        if (!item.getCart().getUserId().equals(userId)) {
            throw new IllegalArgumentException("Cart item not found with id: " + itemId);
        }
        return item;
    }

    private void checkAvailableStock(Long variantId, int requestedQuantity) {
        Optional<Inventory> inventoryOpt = inventoryRepository.findByVariantId(variantId);
        if (inventoryOpt.isPresent() && inventoryOpt.get().getAvailableQuantity() < requestedQuantity) {
            throw new IllegalArgumentException("Insufficient stock for variant id: " + variantId);
        }
    }
}
