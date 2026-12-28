package com.kidswear.billing.web;

import com.kidswear.billing.common.IdempotencyConflictException;
import com.kidswear.billing.common.InvalidBillingStateException;
import com.kidswear.billing.common.ResourceNotFoundException;
import com.kidswear.billing.config.SecurityConfig;
import com.kidswear.billing.domain.Invoice;
import com.kidswear.billing.domain.InvoiceStatus;
import com.kidswear.billing.domain.Payment;
import com.kidswear.billing.domain.PaymentStatus;
import com.kidswear.billing.invoice.InvoicePdfService;
import com.kidswear.billing.invoice.InvoiceService;
import com.kidswear.billing.invoice.MinioStorageService;
import com.kidswear.billing.invoice.UpiQrService;
import com.kidswear.billing.payment.PaymentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BillingController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class BillingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private InvoiceService invoiceService;

    @MockBean
    private InvoicePdfService invoicePdfService;

    @MockBean
    private MinioStorageService minioStorageService;

    @MockBean
    private UpiQrService upiQrService;

    @MockBean
    private PaymentService paymentService;

    @MockBean
    private JwtDecoder jwtDecoder;

    @Test
    void unauthenticatedRequestReturns401() throws Exception {
        mockMvc.perform(get("/api/v1/billing/invoices/{id}", UUID.randomUUID()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getInvoiceReturns200WithPayload() throws Exception {
        UUID invoiceId = UUID.randomUUID();
        Invoice invoice = Invoice.builder()
                .id(invoiceId)
                .invoiceNumber("INV-2026-WEB01")
                .orderId("ORD-WEB-1")
                .customerId("CUST-WEB-1")
                .subtotal(new BigDecimal("499.00"))
                .taxAmount(new BigDecimal("24.95"))
                .shippingAmount(BigDecimal.ZERO)
                .totalAmount(new BigDecimal("523.95"))
                .currency("INR")
                .status(InvoiceStatus.ISSUED)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        when(invoiceService.getById(invoiceId)).thenReturn(invoice);

        mockMvc.perform(get("/api/v1/billing/invoices/{id}", invoiceId).with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.invoiceNumber").value("INV-2026-WEB01"))
                .andExpect(jsonPath("$.orderId").value("ORD-WEB-1"))
                .andExpect(jsonPath("$.status").value("ISSUED"));
    }

    @Test
    void getPaymentReturns200WithPayload() throws Exception {
        UUID invoiceId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        Invoice invoice = Invoice.builder().id(invoiceId).build();
        Payment payment = Payment.builder()
                .id(paymentId)
                .invoice(invoice)
                .orderId("ORD-WEB-1")
                .amount(new BigDecimal("523.95"))
                .currency("INR")
                .provider("sandbox")
                .status(PaymentStatus.SUCCEEDED)
                .idempotencyKey("idem-web-1")
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        when(paymentService.getById(paymentId)).thenReturn(payment);

        mockMvc.perform(get("/api/v1/billing/payments/{id}", paymentId).with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value("ORD-WEB-1"))
                .andExpect(jsonPath("$.status").value("SUCCEEDED"));
    }

    @Test
    void resourceNotFoundMapsTo404() throws Exception {
        UUID invoiceId = UUID.randomUUID();
        when(invoiceService.getById(invoiceId)).thenThrow(new ResourceNotFoundException("Not found"));

        mockMvc.perform(get("/api/v1/billing/invoices/{id}", invoiceId).with(jwt()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void idempotencyConflictMapsTo409() throws Exception {
        UUID paymentId = UUID.randomUUID();
        when(paymentService.getById(paymentId)).thenThrow(new IdempotencyConflictException("Conflict"));

        mockMvc.perform(get("/api/v1/billing/payments/{id}", paymentId).with(jwt()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void invalidBillingStateMapsTo422() throws Exception {
        UUID invoiceId = UUID.randomUUID();
        when(invoiceService.getById(invoiceId)).thenThrow(new InvalidBillingStateException("Invalid state"));

        mockMvc.perform(get("/api/v1/billing/invoices/{id}", invoiceId).with(jwt()))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422));
    }

    @Test
    void invalidUuidMapsTo400() throws Exception {
        mockMvc.perform(get("/api/v1/billing/invoices/not-a-uuid").with(jwt()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }
}
