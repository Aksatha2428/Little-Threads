package com.kidswear.billing.grpc;

import com.kidswear.billing.common.InvalidBillingStateException;
import com.kidswear.billing.common.ResourceNotFoundException;
import com.kidswear.billing.invoice.InvoiceService;
import com.kidswear.order.grpc.v1.GetOrderDetailsRequest;
import com.kidswear.order.grpc.v1.GetOrderDetailsResponse;
import com.kidswear.order.grpc.v1.OrderLineItem;
import com.kidswear.order.grpc.v1.OrderServiceGrpc;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * gRPC client adapter for {@code order-service}, mapping order details to {@link InvoiceService} inputs.
 */
@Component
@Slf4j
public class OrderGrpcClient {

    private static final long DEADLINE_SECONDS = 5L;

    @GrpcClient("order-service")
    private OrderServiceGrpc.OrderServiceBlockingStub orderStub;

    public record OrderInvoiceData(
            String orderId,
            String customerId,
            String customerStateCode,
            String currency,
            BigDecimal shippingAmount,
            List<InvoiceService.InvoiceLineInput> items
    ) {
    }

    public OrderInvoiceData fetchOrderForInvoice(String orderId) {
        if (orderId == null || orderId.isBlank()) {
            throw new IllegalArgumentException("orderId must not be blank");
        }
        try {
            GetOrderDetailsResponse response = orderStub
                    .withDeadlineAfter(DEADLINE_SECONDS, TimeUnit.SECONDS)
                    .getOrderDetails(GetOrderDetailsRequest.newBuilder().setOrderId(orderId).build());

            List<InvoiceService.InvoiceLineInput> lineInputs = response.getItemsList().stream()
                    .map(OrderGrpcClient::toLineInput)
                    .toList();

            BigDecimal shipping = parseBigDecimalOrDefault(response.getShipping(), BigDecimal.ZERO);
            return new OrderInvoiceData(
                    response.getOrderId(),
                    response.getCustomerId(),
                    response.getCustomerStateCode(),
                    response.getCurrency(),
                    shipping,
                    lineInputs
            );
        } catch (StatusRuntimeException e) {
            Status.Code code = e.getStatus().getCode();
            log.warn("order-service gRPC call failed for orderId={} status={}", orderId, e.getStatus(), e);
            if (code == Status.Code.NOT_FOUND) {
                throw new ResourceNotFoundException("Order not found in order-service: " + orderId);
            }
            if (code == Status.Code.INVALID_ARGUMENT) {
                throw new IllegalArgumentException("Invalid orderId: " + orderId);
            }
            throw new InvalidBillingStateException("order-service unavailable (" + code + ") for order " + orderId);
        }
    }

    private static InvoiceService.InvoiceLineInput toLineInput(OrderLineItem item) {
        return new InvoiceService.InvoiceLineInput(
                item.getSku(),
                item.getDescription(),
                item.getCategory(),
                item.getQuantity(),
                parseBigDecimalOrDefault(item.getUnitPrice(), BigDecimal.ZERO),
                null
        );
    }

    private static BigDecimal parseBigDecimalOrDefault(String value, BigDecimal fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        return new BigDecimal(value.trim());
    }
}
