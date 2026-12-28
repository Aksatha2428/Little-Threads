package com.kidswear.billing.invoice;

import com.kidswear.billing.domain.Invoice;
import com.kidswear.billing.domain.InvoiceItem;
import com.kidswear.billing.domain.InvoiceStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class InvoicePdfServiceTest {

    @Test
    void renderInvoicePdfProducesValidPdfHeader() {
        BillingSellerProperties seller = new BillingSellerProperties();
        seller.setName("Little Threads Pvt Ltd");
        seller.setGstin("19AAAAA0000A1Z5");
        seller.setStateCode("19");
        seller.setAddress("Kolkata, WB");

        InvoicePdfService pdfService = new InvoicePdfService(seller);

        Invoice invoice = Invoice.builder()
                .id(UUID.randomUUID())
                .invoiceNumber("INV-2026-PDF01")
                .orderId("ORD-PDF-1")
                .customerId("CUST-1")
                .customerStateCode("19")
                .subtotal(new BigDecimal("499.00"))
                .taxAmount(new BigDecimal("24.95"))
                .shippingAmount(BigDecimal.ZERO)
                .totalAmount(new BigDecimal("523.95"))
                .currency("INR")
                .status(InvoiceStatus.ISSUED)
                .createdAt(Instant.now())
                .build();
        invoice.addItem(InvoiceItem.builder()
                .sku("KID-TEE-01")
                .description("Organic Cotton Tee")
                .category("APPAREL")
                .quantity(1)
                .unitPrice(new BigDecimal("499.00"))
                .taxRate(new BigDecimal("5.00"))
                .lineTotal(new BigDecimal("523.95"))
                .build());

        byte[] pdfBytes = pdfService.renderInvoicePdf(invoice);

        assertThat(pdfBytes).isNotEmpty();
        assertThat(new String(pdfBytes, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
    }
}
