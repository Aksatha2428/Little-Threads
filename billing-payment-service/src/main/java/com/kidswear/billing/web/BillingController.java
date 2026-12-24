package com.kidswear.billing.web;

import com.kidswear.billing.domain.Invoice;
import com.kidswear.billing.domain.InvoiceItem;
import com.kidswear.billing.domain.InvoiceStatus;
import com.kidswear.billing.domain.Payment;
import com.kidswear.billing.domain.PaymentStatus;
import com.kidswear.billing.invoice.InvoicePdfService;
import com.kidswear.billing.invoice.InvoiceService;
import com.kidswear.billing.invoice.MinioStorageService;
import com.kidswear.billing.payment.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/billing")
@RequiredArgsConstructor
public class BillingController {

    private final InvoiceService invoiceService;
    private final InvoicePdfService invoicePdfService;
    private final MinioStorageService minioStorageService;
    private final PaymentService paymentService;

    public record InvoiceItemResponse(
            String sku,
            String description,
            String category,
            int quantity,
            BigDecimal unitPrice,
            BigDecimal taxRate,
            BigDecimal lineTotal
    ) {
    }

    public record InvoiceResponse(
            UUID id,
            String invoiceNumber,
            String orderId,
            String customerId,
            String customerStateCode,
            BigDecimal subtotal,
            BigDecimal taxAmount,
            BigDecimal shippingAmount,
            BigDecimal totalAmount,
            String currency,
            InvoiceStatus status,
            String pdfObjectKey,
            List<InvoiceItemResponse> items,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record PaymentResponse(
            UUID id,
            UUID invoiceId,
            String orderId,
            BigDecimal amount,
            String currency,
            String provider,
            String providerReference,
            PaymentStatus status,
            String idempotencyKey,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    @GetMapping("/invoices/{invoiceId}")
    public InvoiceResponse getInvoice(@PathVariable UUID invoiceId) {
        return toInvoiceResponse(invoiceService.getById(invoiceId));
    }

    @GetMapping("/invoices/by-order/{orderId}")
    public InvoiceResponse getInvoiceByOrder(@PathVariable String orderId) {
        return toInvoiceResponse(invoiceService.getByOrderId(orderId));
    }

    @GetMapping("/invoices/{invoiceId}/pdf")
    public ResponseEntity<byte[]> downloadInvoicePdf(@PathVariable UUID invoiceId) {
        Invoice invoice = invoiceService.getById(invoiceId);
        byte[] pdfBytes = invoice.getPdfObjectKey() != null && !invoice.getPdfObjectKey().isBlank()
                ? minioStorageService.downloadInvoicePdf(invoice.getPdfObjectKey())
                : invoicePdfService.renderInvoicePdf(invoice);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename(invoice.getInvoiceNumber() + ".pdf")
                .build());
        return ResponseEntity.ok().headers(headers).body(pdfBytes);
    }

    @GetMapping("/payments/{paymentId}")
    public PaymentResponse getPayment(@PathVariable UUID paymentId) {
        return toPaymentResponse(paymentService.getById(paymentId));
    }

    @GetMapping("/payments/by-order/{orderId}")
    public List<PaymentResponse> getPaymentsByOrder(@PathVariable String orderId) {
        return paymentService.getByOrderId(orderId).stream()
                .map(BillingController::toPaymentResponse)
                .toList();
    }

    private static InvoiceResponse toInvoiceResponse(Invoice invoice) {
        List<InvoiceItemResponse> items = invoice.getItems().stream()
                .map(BillingController::toItemResponse)
                .toList();
        return new InvoiceResponse(
                invoice.getId(),
                invoice.getInvoiceNumber(),
                invoice.getOrderId(),
                invoice.getCustomerId(),
                invoice.getCustomerStateCode(),
                invoice.getSubtotal(),
                invoice.getTaxAmount(),
                invoice.getShippingAmount(),
                invoice.getTotalAmount(),
                invoice.getCurrency(),
                invoice.getStatus(),
                invoice.getPdfObjectKey(),
                items,
                invoice.getCreatedAt(),
                invoice.getUpdatedAt()
        );
    }

    private static InvoiceItemResponse toItemResponse(InvoiceItem item) {
        return new InvoiceItemResponse(
                item.getSku(),
                item.getDescription(),
                item.getCategory(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getTaxRate(),
                item.getLineTotal()
        );
    }

    private static PaymentResponse toPaymentResponse(Payment payment) {
        return new PaymentResponse(
                payment.getId(),
                payment.getInvoice().getId(),
                payment.getOrderId(),
                payment.getAmount(),
                payment.getCurrency(),
                payment.getProvider(),
                payment.getProviderReference(),
                payment.getStatus(),
                payment.getIdempotencyKey(),
                payment.getCreatedAt(),
                payment.getUpdatedAt()
        );
    }
}
