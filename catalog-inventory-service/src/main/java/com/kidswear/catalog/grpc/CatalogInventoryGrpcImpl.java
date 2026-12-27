package com.kidswear.catalog.grpc;

import com.kidswear.catalog.entity.Inventory;
import com.kidswear.catalog.entity.ProductVariant;
import com.kidswear.catalog.repository.InventoryRepository;
import com.kidswear.catalog.repository.ProductVariantRepository;
import com.kidswear.catalog.service.InventoryService;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CatalogInventoryGrpcImpl extends CatalogInventoryGrpcServiceGrpc.CatalogInventoryGrpcServiceImplBase {

    private final ProductVariantRepository productVariantRepository;
    private final InventoryRepository inventoryRepository;
    private final InventoryService inventoryService;

    public CatalogInventoryGrpcImpl(
            ProductVariantRepository productVariantRepository,
            InventoryRepository inventoryRepository,
            InventoryService inventoryService) {
        this.productVariantRepository = productVariantRepository;
        this.inventoryRepository = inventoryRepository;
        this.inventoryService = inventoryService;
    }

    @Override
    @Transactional(readOnly = true)
    public void getVariantPricing(
            VariantPricingRequest request,
            StreamObserver<VariantPricingResponse> responseObserver) {
        try {
            Long variantId = request.getVariantId();
            ProductVariant variant = productVariantRepository.findById(variantId)
                    .orElseThrow(() -> new IllegalArgumentException("Product variant not found with id: " + variantId));

            int availableStock = inventoryRepository.findByVariantId(variantId)
                    .map(Inventory::getAvailableQuantity)
                    .orElse(0);

            String bulkPrice = variant.getB2bBulkPrice() != null
                    ? variant.getB2bBulkPrice().toPlainString()
                    : "";

            VariantPricingResponse response = VariantPricingResponse.newBuilder()
                    .setVariantId(variant.getId())
                    .setSku(variant.getSku())
                    .setProductName(variant.getProduct().getName())
                    .setRetailPrice(variant.getRetailPrice().toPlainString())
                    .setBulkPrice(bulkPrice)
                    .setMoq(variant.getMinB2bQty() != null ? variant.getMinB2bQty() : 10)
                    .setAvailableStock(availableStock)
                    .setActive(Boolean.TRUE.equals(variant.getProduct().getIsActive()))
                    .build();

            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (IllegalArgumentException ex) {
            responseObserver.onError(mapException(ex));
        }
    }

    @Override
    public void reserveStock(
            StockMutationRequest request,
            StreamObserver<StockMutationResponse> responseObserver) {
        try {
            Inventory updated = inventoryService.reserveStock(request.getVariantId(), request.getQuantity());
            sendMutationResponse(responseObserver, "Stock reserved for order " + request.getOrderReference(), updated);
        } catch (IllegalArgumentException ex) {
            responseObserver.onError(mapException(ex));
        }
    }

    @Override
    public void releaseStock(
            StockMutationRequest request,
            StreamObserver<StockMutationResponse> responseObserver) {
        try {
            Inventory updated = inventoryService.releaseStock(request.getVariantId(), request.getQuantity());
            sendMutationResponse(responseObserver, "Stock released for order " + request.getOrderReference(), updated);
        } catch (IllegalArgumentException ex) {
            responseObserver.onError(mapException(ex));
        }
    }

    @Override
    public void commitStock(
            StockMutationRequest request,
            StreamObserver<StockMutationResponse> responseObserver) {
        try {
            Inventory updated = inventoryService.commitStock(request.getVariantId(), request.getQuantity());
            sendMutationResponse(responseObserver, "Stock committed for order " + request.getOrderReference(), updated);
        } catch (IllegalArgumentException ex) {
            responseObserver.onError(mapException(ex));
        }
    }

    private void sendMutationResponse(
            StreamObserver<StockMutationResponse> responseObserver,
            String message,
            Inventory updated) {
        StockMutationResponse response = StockMutationResponse.newBuilder()
                .setSuccess(true)
                .setMessage(message)
                .setRemainingAvailableStock(updated.getAvailableQuantity())
                .build();
        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }

    private io.grpc.StatusRuntimeException mapException(IllegalArgumentException ex) {
        String msg = ex.getMessage() != null ? ex.getMessage() : "Invalid request";
        String lower = msg.toLowerCase();
        if (lower.contains("not found")) {
            return Status.NOT_FOUND.withDescription(msg).asRuntimeException();
        }
        if (lower.contains("insufficient")) {
            return Status.FAILED_PRECONDITION.withDescription(msg).asRuntimeException();
        }
        return Status.INVALID_ARGUMENT.withDescription(msg).asRuntimeException();
    }
}
