package com.ecommerce.orders.mapper;

import com.ecommerce.orders.dto.response.OrderItemResponse;
import com.ecommerce.orders.dto.response.OrderResponse;
import com.ecommerce.orders.dto.response.RfqResponse;
import com.ecommerce.orders.dto.response.SkuInventoryResponse;
import com.ecommerce.orders.dto.response.TrackingEventResponse;
import com.ecommerce.orders.entity.Order;
import com.ecommerce.orders.entity.OrderItem;
import com.ecommerce.orders.entity.OrderTrackingEvent;
import com.ecommerce.orders.entity.RfqRequest;
import com.ecommerce.orders.entity.SkuInventory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class OrderMapper {

    public OrderResponse toOrderResponse(Order order, Map<Long, SkuInventory> skuLookup) {
        List<OrderItemResponse> itemResponses = order.getItems().stream()
                .map(item -> toOrderItemResponse(item, skuLookup.get(item.getSkuId())))
                .toList();

        return new OrderResponse(
                order.getOrderId(),
                order.getUserId(),
                order.getOrderNumber(),
                order.getOrderType(),
                order.getSubtotal(),
                order.getTaxAmount(),
                order.getTotalAmount(),
                order.getAdvancePaid(),
                order.getBalanceDue(),
                order.getStatus(),
                order.getShippingAddress(),
                order.getNotes(),
                order.getRfqId(),
                order.getCreatedAt(),
                order.getUpdatedAt(),
                itemResponses
        );
    }

    public OrderItemResponse toOrderItemResponse(OrderItem item, SkuInventory sku) {
        return new OrderItemResponse(
                item.getItemId(),
                item.getProductId(),
                item.getSkuId(),
                sku != null ? sku.getSkuCode() : null,
                sku != null ? sku.getProductName() : null,
                sku != null ? sku.getSize() : null,
                sku != null ? sku.getColor() : null,
                item.getQuantity(),
                item.getUnitPrice(),
                item.getLineTotal()
        );
    }

    public TrackingEventResponse toTrackingEventResponse(OrderTrackingEvent event) {
        return new TrackingEventResponse(
                event.getTrackingId(),
                event.getOrderId(),
                event.getStage(),
                event.getLocation(),
                event.getTrackingNumber(),
                event.getRemarks(),
                event.getUpdatedBy(),
                event.getCreatedAt()
        );
    }

    public RfqResponse toRfqResponse(RfqRequest rfq) {
        return new RfqResponse(
                rfq.getRfqId(),
                rfq.getRfqNumber(),
                rfq.getUserId(),
                rfq.getTitle(),
                rfq.getGarmentType(),
                rfq.getFabric(),
                rfq.getColors(),
                rfq.getSizeBreakdown(),
                rfq.getLogoUrl(),
                rfq.getDesignFileUrl(),
                rfq.getQuantity(),
                rfq.getTargetUnitPrice(),
                rfq.getCustomerNotes(),
                rfq.getQuotedUnitPrice(),
                rfq.getQuotedTaxRate(),
                rfq.getQuotedSubtotal(),
                rfq.getQuotedTaxAmount(),
                rfq.getQuotedTotalAmount(),
                rfq.getAdvancePercentage(),
                rfq.getRequiredAdvanceAmount(),
                rfq.getEstimatedLeadDays(),
                rfq.getValidUntil(),
                rfq.getAdminNotes(),
                rfq.getStatus(),
                rfq.getConvertedOrderId(),
                rfq.getCreatedAt(),
                rfq.getUpdatedAt()
        );
    }

    public SkuInventoryResponse toSkuInventoryResponse(SkuInventory sku) {
        return new SkuInventoryResponse(
                sku.getSkuId(),
                sku.getProductId(),
                sku.getSkuCode(),
                sku.getProductName(),
                sku.getSize(),
                sku.getColor(),
                sku.getRetailPrice(),
                sku.getB2bBulkPrice(),
                sku.getMinB2bQty(),
                sku.getAvailableQuantity(),
                sku.getReservedQuantity()
        );
    }
}
