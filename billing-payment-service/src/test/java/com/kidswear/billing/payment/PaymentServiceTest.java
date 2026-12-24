package com.kidswear.billing.payment;

import com.kidswear.billing.common.IdempotencyConflictException;
import com.kidswear.billing.domain.Invoice;
import com.kidswear.billing.domain.InvoiceStatus;
import com.kidswear.billing.domain.Payment;
import com.kidswear.billing.domain.PaymentStatus;
import com.kidswear.billing.repo.InvoiceRepository;
import com.kidswear.billing.repo.PaymentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private InvoiceRepository invoiceRepository;

    @InjectMocks
    private PaymentService paymentService;

    @Test
    void recordPaymentReplaysExistingPaymentOnDuplicateIdempotencyKey() {
        UUID invoiceId = UUID.randomUUID();
        Invoice invoice = Invoice.builder().id(invoiceId).status(InvoiceStatus.ISSUED).currency("INR").build();
        Payment existing = Payment.builder()
                .id(UUID.randomUUID())
                .invoice(invoice)
                .orderId("ORD-100")
                .amount(new BigDecimal("524.95"))
                .currency("INR")
                .provider("sandbox")
                .status(PaymentStatus.PENDING)
                .idempotencyKey("idem-100")
                .build();

        when(paymentRepository.findByIdempotencyKey("idem-100")).thenReturn(Optional.of(existing));

        Payment replayed = paymentService.recordPayment(
                invoiceId, "ORD-100", new BigDecimal("524.95"), "INR", "sandbox", "ref-1", "idem-100");

        assertThat(replayed).isSameAs(existing);
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void recordPaymentThrowsConflictOnMismatchedAmountWithSameIdempotencyKey() {
        UUID invoiceId = UUID.randomUUID();
        Invoice invoice = Invoice.builder().id(invoiceId).status(InvoiceStatus.ISSUED).currency("INR").build();
        Payment existing = Payment.builder()
                .id(UUID.randomUUID())
                .invoice(invoice)
                .orderId("ORD-100")
                .amount(new BigDecimal("524.95"))
                .idempotencyKey("idem-100")
                .build();

        when(paymentRepository.findByIdempotencyKey("idem-100")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> paymentService.recordPayment(
                invoiceId, "ORD-100", new BigDecimal("999.00"), "INR", "sandbox", "ref-1", "idem-100"))
                .isInstanceOf(IdempotencyConflictException.class);
    }

    @Test
    void updateStatusToSucceededMarksLinkedInvoicePaid() {
        UUID paymentId = UUID.randomUUID();
        Invoice invoice = Invoice.builder()
                .id(UUID.randomUUID())
                .invoiceNumber("INV-2026-TEST01")
                .status(InvoiceStatus.ISSUED)
                .build();
        Payment payment = Payment.builder()
                .id(paymentId)
                .invoice(invoice)
                .orderId("ORD-200")
                .amount(new BigDecimal("250.00"))
                .status(PaymentStatus.PENDING)
                .idempotencyKey("idem-200")
                .build();

        when(paymentRepository.findById(paymentId)).thenReturn(Optional.of(payment));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));

        Payment updated = paymentService.updateStatus(paymentId, PaymentStatus.SUCCEEDED, "gw-ref-200");

        assertThat(updated.getStatus()).isEqualTo(PaymentStatus.SUCCEEDED);
        assertThat(updated.getProviderReference()).isEqualTo("gw-ref-200");
        assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.PAID);
        verify(invoiceRepository).save(invoice);
    }
}
