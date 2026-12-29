package com.kidswear.billing.payment;

import com.kidswear.billing.common.IdempotencyConflictException;
import com.kidswear.billing.common.InvalidBillingStateException;
import com.kidswear.billing.common.MoneyUtils;
import com.kidswear.billing.common.ResourceNotFoundException;
import com.kidswear.billing.domain.Invoice;
import com.kidswear.billing.domain.InvoiceStatus;
import com.kidswear.billing.domain.Payment;
import com.kidswear.billing.domain.PaymentStatus;
import com.kidswear.billing.repo.InvoiceRepository;
import com.kidswear.billing.repo.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Handles idempotent payment recording, status transitions, and payment lookups.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final InvoiceRepository invoiceRepository;

    @Transactional
    public Payment recordPayment(
            UUID invoiceId,
            String orderId,
            BigDecimal amount,
            String currency,
            String provider,
            String providerReference,
            String idempotencyKey
    ) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new InvalidBillingStateException("idempotencyKey must not be blank");
        }

        BigDecimal normalizedAmount = MoneyUtils.round(amount);
        Optional<Payment> existingOpt = paymentRepository.findByIdempotencyKey(idempotencyKey);
        if (existingOpt.isPresent()) {
            Payment existing = existingOpt.get();
            boolean sameTarget = existing.getInvoice().getId().equals(invoiceId)
                    && existing.getOrderId().equals(orderId)
                    && existing.getAmount().compareTo(normalizedAmount) == 0;
            if (!sameTarget) {
                throw new IdempotencyConflictException(
                        "Idempotency key already used with different payment details: " + idempotencyKey);
            }
            return existing;
        }

        Invoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found: " + invoiceId));
        if (invoice.getStatus() == InvoiceStatus.VOID) {
            throw new InvalidBillingStateException("Cannot record payment for VOID invoice: " + invoiceId);
        }

        Payment payment = Payment.builder()
                .invoice(invoice)
                .orderId(orderId)
                .amount(normalizedAmount)
                .currency(currency != null && !currency.isBlank() ? currency : invoice.getCurrency())
                .provider(provider)
                .providerReference(providerReference)
                .status(PaymentStatus.PENDING)
                .idempotencyKey(idempotencyKey)
                .build();

        Payment saved = paymentRepository.save(payment);
        log.info("Recorded payment {} for invoice {} order {} (amount={} {})",
                saved.getId(), invoiceId, orderId, saved.getAmount(), saved.getCurrency());
        return saved;
    }

    @Transactional
    public Payment confirmQrPayment(UUID invoiceId, String idempotencyKey, String providerReference) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new InvalidBillingStateException("Idempotency-Key must not be blank");
        }

        Optional<Payment> existingOpt = paymentRepository.findByIdempotencyKey(idempotencyKey);
        if (existingOpt.isPresent()) {
            Payment existing = existingOpt.get();
            if (!existing.getInvoice().getId().equals(invoiceId)) {
                throw new IdempotencyConflictException(
                        "Idempotency-Key already used for a different invoice: " + idempotencyKey);
            }
            return existing;
        }

        Invoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found: " + invoiceId));
        if (invoice.getStatus() == InvoiceStatus.VOID) {
            throw new InvalidBillingStateException("Cannot confirm QR payment for VOID invoice: " + invoiceId);
        }

        Payment payment = Payment.builder()
                .invoice(invoice)
                .orderId(invoice.getOrderId())
                .amount(MoneyUtils.round(invoice.getTotalAmount()))
                .currency(invoice.getCurrency())
                .provider("UPI_QR")
                .providerReference(providerReference)
                .status(PaymentStatus.SUCCEEDED)
                .idempotencyKey(idempotencyKey)
                .build();

        if (invoice.getStatus() != InvoiceStatus.PAID) {
            invoice.setStatus(InvoiceStatus.PAID);
            invoiceRepository.save(invoice);
        }

        Payment saved = paymentRepository.save(payment);
        log.info("Confirmed UPI QR payment {} for invoice {} (amount={} {})",
                saved.getId(), invoiceId, saved.getAmount(), saved.getCurrency());
        return saved;
    }

    @Transactional
    public Payment updateStatus(UUID paymentId, PaymentStatus newStatus, String providerReference) {
        Payment payment = getById(paymentId);
        PaymentStatus current = payment.getStatus();

        if (current == newStatus) {
            if (providerReference != null && !providerReference.isBlank()) {
                payment.setProviderReference(providerReference);
                return paymentRepository.save(payment);
            }
            return payment;
        }

        if (current == PaymentStatus.REFUNDED) {
            throw new InvalidBillingStateException("Cannot transition payment from REFUNDED to " + newStatus);
        }
        if (newStatus == PaymentStatus.REFUNDED && current != PaymentStatus.SUCCEEDED) {
            throw new InvalidBillingStateException("Only SUCCEEDED payments can be refunded");
        }

        payment.setStatus(newStatus);
        if (providerReference != null && !providerReference.isBlank()) {
            payment.setProviderReference(providerReference);
        }

        if (newStatus == PaymentStatus.SUCCEEDED) {
            Invoice invoice = payment.getInvoice();
            if (invoice.getStatus() != InvoiceStatus.VOID && invoice.getStatus() != InvoiceStatus.PAID) {
                invoice.setStatus(InvoiceStatus.PAID);
                invoiceRepository.save(invoice);
            }
        }

        log.info("Updated payment {} status {} -> {}", paymentId, current, newStatus);
        return paymentRepository.save(payment);
    }

    @Transactional(readOnly = true)
    public Payment getById(UUID paymentId) {
        return paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found: " + paymentId));
    }

    @Transactional(readOnly = true)
    public Payment getByIdempotencyKey(String idempotencyKey) {
        return paymentRepository.findByIdempotencyKey(idempotencyKey)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found for idempotencyKey: " + idempotencyKey));
    }

    @Transactional(readOnly = true)
    public List<Payment> getByOrderId(String orderId) {
        return paymentRepository.findByOrderId(orderId);
    }
}
