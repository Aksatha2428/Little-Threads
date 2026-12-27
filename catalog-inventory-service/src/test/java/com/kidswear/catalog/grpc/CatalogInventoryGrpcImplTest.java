package com.kidswear.catalog.grpc;

import com.kidswear.catalog.entity.Category;
import com.kidswear.catalog.entity.Inventory;
import com.kidswear.catalog.entity.Product;
import com.kidswear.catalog.entity.ProductVariant;
import com.kidswear.catalog.repository.InventoryRepository;
import com.kidswear.catalog.repository.ProductVariantRepository;
import com.kidswear.catalog.service.InventoryService;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CatalogInventoryGrpcImplTest {

    @Mock
    private ProductVariantRepository productVariantRepository;

    @Mock
    private InventoryRepository inventoryRepository;

    @Mock
    private InventoryService inventoryService;

    @InjectMocks
    private CatalogInventoryGrpcImpl grpcImpl;

    @Test
    void getVariantPricingReturnsExactStringsAndHandlesNotFound() {
        Category cat = new Category("Tees", "tees", "");
        Product product = new Product(cat, "Dino Tee", "", "LT", "Cotton", "BOYS");
        ProductVariant variant = new ProductVariant(
                product, "LT-DINO-4Y", "4-5Y", "Blue",
                new BigDecimal("499.00"), new BigDecimal("349.00"), 10, null);
        variant.setId(10L);
        Inventory inv = new Inventory(variant, 15, 0, 5);

        when(productVariantRepository.findById(10L)).thenReturn(Optional.of(variant));
        when(inventoryRepository.findByVariantId(10L)).thenReturn(Optional.of(inv));

        AtomicReference<VariantPricingResponse> respRef = new AtomicReference<>();
        grpcImpl.getVariantPricing(
                VariantPricingRequest.newBuilder().setVariantId(10L).build(),
                new StreamObserver<>() {
                    @Override public void onNext(VariantPricingResponse value) { respRef.set(value); }
                    @Override public void onError(Throwable t) {}
                    @Override public void onCompleted() {}
                });

        VariantPricingResponse resp = respRef.get();
        assertNotNull(resp);
        assertEquals("LT-DINO-4Y", resp.getSku());
        assertEquals("499.00", resp.getRetailPrice());
        assertEquals("349.00", resp.getBulkPrice());
        assertEquals(15, resp.getAvailableStock());
        assertTrue(resp.getActive());

        when(productVariantRepository.findById(99L)).thenReturn(Optional.empty());
        AtomicReference<Throwable> errRef = new AtomicReference<>();
        grpcImpl.getVariantPricing(
                VariantPricingRequest.newBuilder().setVariantId(99L).build(),
                new StreamObserver<>() {
                    @Override public void onNext(VariantPricingResponse value) {}
                    @Override public void onError(Throwable t) { errRef.set(t); }
                    @Override public void onCompleted() {}
                });
        assertEquals(Status.Code.NOT_FOUND, ((StatusRuntimeException) errRef.get()).getStatus().getCode());
    }

    @Test
    void stockMutationsReturnSuccessAndMapInsufficientStock() {
        Inventory inv = new Inventory(new ProductVariant(), 7, 3, 5);
        when(inventoryService.reserveStock(10L, 3)).thenReturn(inv);
        when(inventoryService.reserveStock(10L, 99))
                .thenThrow(new IllegalArgumentException("Insufficient stock for variant id: 10"));

        AtomicReference<StockMutationResponse> okRef = new AtomicReference<>();
        grpcImpl.reserveStock(
                StockMutationRequest.newBuilder().setVariantId(10L).setQuantity(3).setOrderReference("ORD-1").build(),
                new StreamObserver<>() {
                    @Override public void onNext(StockMutationResponse value) { okRef.set(value); }
                    @Override public void onError(Throwable t) {}
                    @Override public void onCompleted() {}
                });
        assertTrue(okRef.get().getSuccess());
        assertEquals(7, okRef.get().getRemainingAvailableStock());

        AtomicReference<Throwable> errRef = new AtomicReference<>();
        grpcImpl.reserveStock(
                StockMutationRequest.newBuilder().setVariantId(10L).setQuantity(99).setOrderReference("ORD-2").build(),
                new StreamObserver<>() {
                    @Override public void onNext(StockMutationResponse value) {}
                    @Override public void onError(Throwable t) { errRef.set(t); }
                    @Override public void onCompleted() {}
                });
        assertEquals(Status.Code.FAILED_PRECONDITION, ((StatusRuntimeException) errRef.get()).getStatus().getCode());
    }
}

