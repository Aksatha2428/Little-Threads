package com.kidswear.billing.web;

import com.kidswear.billing.domain.CustomerType;
import com.kidswear.billing.domain.Invoice;
import com.kidswear.billing.domain.InvoiceItem;
import com.kidswear.billing.domain.InvoiceStatus;
import com.kidswear.billing.domain.Payment;
import com.kidswear.billing.domain.PaymentStatus;
import com.kidswear.billing.invoice.InvoicePdfService;
import com.kidswear.billing.invoice.InvoiceService;
import com.kidswear.billing.invoice.MinioStorageService;
import com.kidswear.billing.invoice.UpiQrService;
import com.kidswear.billing.payment.PaymentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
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
    private final UpiQrService upiQrService;
    private final PaymentService paymentService;

    public record LineItemRequest(
            @NotBlank String sku,
            @NotBlank String description,
            String category,
            @Min(1) int quantity,
            @NotNull BigDecimal unitPrice,
            BigDecimal taxRate
    ) {
    }

    public record CalculateInvoiceRequest(
            @NotBlank String orderId,
            String customerId,
            CustomerType customerType,
            String regionCode,
            String currency,
            BigDecimal shippingAmount,
            @NotEmpty @Valid List<LineItemRequest> items
    ) {
    }

    public record ConfirmQrPaymentRequest(
            @NotNull UUID invoiceId,
            String providerReference
    ) {
    }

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
            CustomerType customerType,
            BigDecimal subtotal,
            BigDecimal taxAmount,
            BigDecimal cgstAmount,
            BigDecimal sgstAmount,
            BigDecimal shippingAmount,
            BigDecimal totalAmount,
            BigDecimal grandTotal,
            String currency,
            InvoiceStatus status,
            String pdfObjectKey,
            String upiPayload,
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

    @PostMapping("/invoices/calculate-and-fetch")
    public InvoiceResponse calculateAndFetchInvoice(@Valid @RequestBody CalculateInvoiceRequest request) {
        List<InvoiceService.InvoiceLineInput> lineInputs = request.items().stream()
                .map(item -> new InvoiceService.InvoiceLineInput(
                        item.sku(),
                        item.description(),
                        item.category(),
                        item.quantity(),
                        item.unitPrice(),
                        item.taxRate()
                ))
                .toList();

        Invoice invoice = invoiceService.calculateAndFetchInvoice(
                request.orderId(),
                request.customerId(),
                request.regionCode(),
                request.customerType(),
                request.currency(),
                request.shippingAmount(),
                lineInputs
        );
        return toInvoiceResponse(invoice);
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

    @GetMapping(value = "/invoices/{invoiceId}/qr", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> getInvoiceQr(@PathVariable UUID invoiceId) {
        Invoice invoice = invoiceService.getById(invoiceId);
        String payload = invoice.getUpiQrPayload() != null && !invoice.getUpiQrPayload().isBlank()
                ? invoice.getUpiQrPayload()
                : upiQrService.buildUpiPayload(invoice.getTotalAmount(), invoice.getInvoiceNumber());
        byte[] png = upiQrService.generateQrPng(payload);
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .body(png);
    }

    @PostMapping("/payments/confirm-qr")
    public PaymentResponse confirmQrPayment(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody ConfirmQrPaymentRequest request
    ) {
        Payment payment = paymentService.confirmQrPayment(
                request.invoiceId(),
                idempotencyKey,
                request.providerReference()
        );
        return toPaymentResponse(payment);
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

    private InvoiceResponse toInvoiceResponse(Invoice invoice) {
        List<InvoiceItemResponse> items = invoice.getItems().stream()
                .map(BillingController::toItemResponse)
                .toList();
        String upiPayload = invoice.getUpiQrPayload() != null && !invoice.getUpiQrPayload().isBlank()
                ? invoice.getUpiQrPayload()
                : upiQrService.buildUpiPayload(invoice.getTotalAmount(), invoice.getInvoiceNumber());
        return new InvoiceResponse(
                invoice.getId(),
                invoice.getInvoiceNumber(),
                invoice.getOrderId(),
                invoice.getCustomerId(),
                invoice.getCustomerStateCode(),
                invoice.getCustomerType(),
                invoice.getSubtotal(),
                invoice.getTaxAmount(),
                invoice.getCgstAmount(),
                invoice.getSgstAmount(),
                invoice.getShippingAmount(),
                invoice.getTotalAmount(),
                invoice.getTotalAmount(),
                invoice.getCurrency(),
                invoice.getStatus(),
                invoice.getPdfObjectKey(),
                upiPayload,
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
