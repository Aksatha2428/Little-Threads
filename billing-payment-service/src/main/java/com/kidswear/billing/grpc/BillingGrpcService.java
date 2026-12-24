package com.kidswear.billing.grpc;

import com.kidswear.billing.common.IdempotencyConflictException;
import com.kidswear.billing.common.InvalidBillingStateException;
import com.kidswear.billing.common.MoneyUtils;
import com.kidswear.billing.common.ResourceNotFoundException;
import com.kidswear.billing.domain.Invoice;
import com.kidswear.billing.domain.InvoiceItem;
import com.kidswear.billing.domain.Payment;
import com.kidswear.billing.grpc.v1.BillingServiceGrpc;
import com.kidswear.billing.grpc.v1.GenerateInvoiceRequest;
import com.kidswear.billing.grpc.v1.GenerateInvoiceResponse;
import com.kidswear.billing.grpc.v1.GetInvoiceRequest;
import com.kidswear.billing.grpc.v1.GetInvoiceResponse;
import com.kidswear.billing.grpc.v1.GetPaymentStatusRequest;
import com.kidswear.billing.grpc.v1.GetPaymentStatusResponse;
import com.kidswear.billing.grpc.v1.InvoiceLineItem;
import com.kidswear.billing.grpc.v1.RecordPaymentRequest;
import com.kidswear.billing.grpc.v1.RecordPaymentResponse;
import com.kidswear.billing.invoice.InvoiceService;
import com.kidswear.billing.payment.PaymentService;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.server.service.GrpcService;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * gRPC server adapter exposing {@link BillingServiceGrpc} operations.
 */
@GrpcService
@RequiredArgsConstructor
@Slf4j
public class BillingGrpcService extends BillingServiceGrpc.BillingServiceImplBase {

    private final InvoiceService invoiceService;
    private final PaymentService paymentService;
    private final OrderGrpcClient orderGrpcClient;

    @Override
    public void generateInvoice(
            GenerateInvoiceRequest request,
            StreamObserver<GenerateInvoiceResponse> responseObserver
    ) {
        try {
            if (request.getOrderId().isBlank()) {
                throw new IllegalArgumentException("order_id must not be blank");
            }

            Invoice invoice;
            if (request.getItemsCount() > 0) {
                List<InvoiceService.InvoiceLineInput> lineInputs = request.getItemsList().stream()
                        .map(BillingGrpcService::toLineInput)
                        .toList();
                invoice = invoiceService.createInvoice(
                        request.getOrderId(),
                        request.getCustomerId(),
                        request.getCustomerStateCode(),
                        request.getCurrency(),
                        BigDecimal.ZERO,
                        lineInputs
                );
            } else {
                OrderGrpcClient.OrderInvoiceData orderData =
                        orderGrpcClient.fetchOrderForInvoice(request.getOrderId());
                String customerId = hasText(request.getCustomerId())
                        ? request.getCustomerId() : orderData.customerId();
                String stateCode = hasText(request.getCustomerStateCode())
                        ? request.getCustomerStateCode() : orderData.customerStateCode();
                String currency = hasText(request.getCurrency())
                        ? request.getCurrency() : orderData.currency();
                invoice = invoiceService.createInvoice(
                        orderData.orderId(),
                        customerId,
                        stateCode,
                        currency,
                        orderData.shippingAmount(),
                        orderData.items()
                );
            }

            GenerateInvoiceResponse response = GenerateInvoiceResponse.newBuilder()
                    .setInvoiceId(invoice.getId().toString())
                    .setInvoiceNumber(invoice.getInvoiceNumber())
                    .setOrderId(invoice.getOrderId())
                    .setSubtotal(formatDecimal(invoice.getSubtotal()))
                    .setTaxAmount(formatDecimal(invoice.getTaxAmount()))
                    .setTotalAmount(formatDecimal(invoice.getTotalAmount()))
                    .setCurrency(invoice.getCurrency())
                    .setStatus(invoice.getStatus().toProto())
                    .setPdfObjectKey(nullToEmpty(invoice.getPdfObjectKey()))
                    .setCreatedAt(formatInstant(invoice.getCreatedAt()))
                    .build();
            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (Exception ex) {
            handleError(responseObserver, ex);
        }
    }

    @Override
    public void getInvoice(
            GetInvoiceRequest request,
            StreamObserver<GetInvoiceResponse> responseObserver
    ) {
        try {
            Invoice invoice = switch (request.getLookupCase()) {
                case INVOICE_ID -> invoiceService.getById(parseUuid(request.getInvoiceId(), "invoice_id"));
                case ORDER_ID -> invoiceService.getByOrderId(request.getOrderId());
                case LOOKUP_NOT_SET -> throw new IllegalArgumentException("Either invoice_id or order_id is required");
            };

            GetInvoiceResponse.Builder builder = GetInvoiceResponse.newBuilder()
                    .setInvoiceId(invoice.getId().toString())
                    .setInvoiceNumber(invoice.getInvoiceNumber())
                    .setOrderId(invoice.getOrderId())
                    .setCustomerId(invoice.getCustomerId())
                    .setSubtotal(formatDecimal(invoice.getSubtotal()))
                    .setTaxAmount(formatDecimal(invoice.getTaxAmount()))
                    .setTotalAmount(formatDecimal(invoice.getTotalAmount()))
                    .setCurrency(invoice.getCurrency())
                    .setStatus(invoice.getStatus().toProto())
                    .setPdfObjectKey(nullToEmpty(invoice.getPdfObjectKey()))
                    .setCreatedAt(formatInstant(invoice.getCreatedAt()))
                    .setUpdatedAt(formatInstant(invoice.getUpdatedAt()));

            for (InvoiceItem item : invoice.getItems()) {
                builder.addItems(toProtoItem(item));
            }

            responseObserver.onNext(builder.build());
            responseObserver.onCompleted();
        } catch (Exception ex) {
            handleError(responseObserver, ex);
        }
    }

    @Override
    public void recordPayment(
            RecordPaymentRequest request,
            StreamObserver<RecordPaymentResponse> responseObserver
    ) {
        try {
            UUID invoiceId = parseUuid(request.getInvoiceId(), "invoice_id");
            BigDecimal amount = parseBigDecimal(request.getAmount(), "amount");

            Payment payment = paymentService.recordPayment(
                    invoiceId,
                    request.getOrderId(),
                    amount,
                    request.getCurrency(),
                    request.getProvider(),
                    request.getProviderReference(),
                    request.getIdempotencyKey()
            );

            RecordPaymentResponse response = RecordPaymentResponse.newBuilder()
                    .setPaymentId(payment.getId().toString())
                    .setInvoiceId(payment.getInvoice().getId().toString())
                    .setOrderId(payment.getOrderId())
                    .setAmount(formatDecimal(payment.getAmount()))
                    .setCurrency(payment.getCurrency())
                    .setProvider(payment.getProvider())
                    .setProviderReference(nullToEmpty(payment.getProviderReference()))
                    .setStatus(payment.getStatus().toProto())
                    .setCreatedAt(formatInstant(payment.getCreatedAt()))
                    .build();
            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (Exception ex) {
            handleError(responseObserver, ex);
        }
    }

    @Override
    public void getPaymentStatus(
            GetPaymentStatusRequest request,
            StreamObserver<GetPaymentStatusResponse> responseObserver
    ) {
        try {
            Payment payment = switch (request.getLookupCase()) {
                case PAYMENT_ID -> paymentService.getById(parseUuid(request.getPaymentId(), "payment_id"));
                case IDEMPOTENCY_KEY -> paymentService.getByIdempotencyKey(request.getIdempotencyKey());
                case ORDER_ID -> {
                    List<Payment> payments = paymentService.getByOrderId(request.getOrderId());
                    if (payments.isEmpty()) {
                        throw new ResourceNotFoundException("No payment found for order: " + request.getOrderId());
                    }
                    yield payments.get(payments.size() - 1);
                }
                case LOOKUP_NOT_SET ->
                    throw new IllegalArgumentException("One of payment_id, order_id, or idempotency_key is required");
            };

            GetPaymentStatusResponse response = GetPaymentStatusResponse.newBuilder()
                    .setPaymentId(payment.getId().toString())
                    .setInvoiceId(payment.getInvoice().getId().toString())
                    .setOrderId(payment.getOrderId())
                    .setAmount(formatDecimal(payment.getAmount()))
                    .setCurrency(payment.getCurrency())
                    .setProvider(payment.getProvider())
                    .setProviderReference(nullToEmpty(payment.getProviderReference()))
                    .setStatus(payment.getStatus().toProto())
                    .setUpdatedAt(formatInstant(payment.getUpdatedAt()))
                    .build();
            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (Exception ex) {
            handleError(responseObserver, ex);
        }
    }

    private static InvoiceService.InvoiceLineInput toLineInput(InvoiceLineItem item) {
        BigDecimal unitPrice = parseBigDecimal(item.getUnitPrice(), "unit_price");
        BigDecimal explicitTaxRate = hasText(item.getTaxRate())
                ? parseBigDecimal(item.getTaxRate(), "tax_rate")
                : null;
        return new InvoiceService.InvoiceLineInput(
                item.getSku(),
                item.getDescription(),
                null,
                item.getQuantity(),
                unitPrice,
                explicitTaxRate
        );
    }

    private static InvoiceLineItem toProtoItem(InvoiceItem item) {
        return InvoiceLineItem.newBuilder()
                .setSku(item.getSku())
                .setDescription(item.getDescription())
                .setQuantity(item.getQuantity())
                .setUnitPrice(formatDecimal(item.getUnitPrice()))
                .setTaxRate(formatDecimal(item.getTaxRate()))
                .setLineTotal(formatDecimal(item.getLineTotal()))
                .build();
    }

    private static UUID parseUuid(String raw, String fieldName) {
        if (!hasText(raw)) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return UUID.fromString(raw.trim());
    }

    private static BigDecimal parseBigDecimal(String raw, String fieldName) {
        if (!hasText(raw)) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return new BigDecimal(raw.trim());
    }

    private static String formatDecimal(BigDecimal value) {
        return MoneyUtils.round(value).toPlainString();
    }

    private static String formatInstant(Instant instant) {
        return instant != null ? instant.toString() : "";
    }

    private static String nullToEmpty(String value) {
        return value != null ? value : "";
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static void handleError(StreamObserver<?> observer, Exception ex) {
        StatusRuntimeException sre;
        if (ex instanceof StatusRuntimeException existing) {
            sre = existing;
        } else if (ex instanceof ResourceNotFoundException) {
            sre = Status.NOT_FOUND.withDescription(ex.getMessage()).asRuntimeException();
        } else if (ex instanceof IdempotencyConflictException) {
            sre = Status.ALREADY_EXISTS.withDescription(ex.getMessage()).asRuntimeException();
        } else if (ex instanceof InvalidBillingStateException) {
            sre = Status.FAILED_PRECONDITION.withDescription(ex.getMessage()).asRuntimeException();
        } else if (ex instanceof IllegalArgumentException) {
            sre = Status.INVALID_ARGUMENT.withDescription(ex.getMessage()).asRuntimeException();
        } else {
            log.error("Unexpected error in BillingGrpcService", ex);
            sre = Status.INTERNAL.withDescription("Internal billing error").withCause(ex).asRuntimeException();
        }
        observer.onError(sre);
    }
}
