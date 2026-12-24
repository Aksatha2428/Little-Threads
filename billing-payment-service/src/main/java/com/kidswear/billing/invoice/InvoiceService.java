package com.kidswear.billing.invoice;

import com.kidswear.billing.common.InvalidBillingStateException;
import com.kidswear.billing.common.MoneyUtils;
import com.kidswear.billing.common.ResourceNotFoundException;
import com.kidswear.billing.domain.Invoice;
import com.kidswear.billing.domain.InvoiceItem;
import com.kidswear.billing.domain.InvoiceStatus;
import com.kidswear.billing.repo.InvoiceRepository;
import com.kidswear.billing.tax.TaxCalculationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Year;
import java.util.List;
import java.util.UUID;

/**
 * Coordinates invoice creation, tax calculation, PDF rendering, storage upload, and lookups.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final TaxCalculationService taxCalculationService;
    private final InvoicePdfService invoicePdfService;
    private final MinioStorageService minioStorageService;

    public record InvoiceLineInput(
            String sku,
            String description,
            String category,
            int quantity,
            BigDecimal unitPrice,
            BigDecimal explicitTaxRate
    ) {
    }

    @Transactional
    public Invoice createInvoice(
            String orderId,
            String customerId,
            String customerStateCode,
            String currency,
            BigDecimal shippingAmount,
            List<InvoiceLineInput> lineInputs
    ) {
        if (lineInputs == null || lineInputs.isEmpty()) {
            throw new InvalidBillingStateException("Invoice must contain at least one line item");
        }
        if (invoiceRepository.findByOrderId(orderId).isPresent()) {
            throw new InvalidBillingStateException("Invoice already exists for order: " + orderId);
        }

        LocalDate effectiveDate = LocalDate.now();
        BigDecimal subtotal = MoneyUtils.round(BigDecimal.ZERO);
        BigDecimal totalTax = MoneyUtils.round(BigDecimal.ZERO);

        Invoice invoice = Invoice.builder()
                .invoiceNumber(generateInvoiceNumber())
                .orderId(orderId)
                .customerId(customerId)
                .customerStateCode(customerStateCode)
                .currency(currency != null && !currency.isBlank() ? currency : "INR")
                .shippingAmount(MoneyUtils.round(shippingAmount))
                .status(InvoiceStatus.ISSUED)
                .subtotal(MoneyUtils.round(BigDecimal.ZERO))
                .taxAmount(MoneyUtils.round(BigDecimal.ZERO))
                .totalAmount(MoneyUtils.round(BigDecimal.ZERO))
                .build();

        for (InvoiceLineInput line : lineInputs) {
            if (line.quantity() <= 0) {
                throw new InvalidBillingStateException("Line item quantity must be positive for SKU: " + line.sku());
            }
            BigDecimal unitPrice = MoneyUtils.round(line.unitPrice());
            BigDecimal lineSubtotal = MoneyUtils.round(unitPrice.multiply(BigDecimal.valueOf(line.quantity())));

            TaxCalculationService.TaxBreakdown tax = line.explicitTaxRate() != null
                    ? taxCalculationService.calculateLineTax(lineSubtotal, line.explicitTaxRate())
                    : taxCalculationService.calculateLineTax(lineSubtotal, customerStateCode, line.category(), effectiveDate);

            BigDecimal lineTotal = MoneyUtils.sum(lineSubtotal, tax.taxAmount());

            InvoiceItem item = InvoiceItem.builder()
                    .sku(line.sku())
                    .description(line.description())
                    .category(line.category())
                    .quantity(line.quantity())
                    .unitPrice(unitPrice)
                    .taxRate(tax.taxRate())
                    .lineTotal(lineTotal)
                    .build();
            invoice.addItem(item);

            subtotal = MoneyUtils.sum(subtotal, lineSubtotal);
            totalTax = MoneyUtils.sum(totalTax, tax.taxAmount());
        }

        invoice.setSubtotal(subtotal);
        invoice.setTaxAmount(totalTax);
        invoice.setTotalAmount(MoneyUtils.sum(subtotal, totalTax, invoice.getShippingAmount()));

        Invoice saved = invoiceRepository.save(invoice);
        byte[] pdfBytes = invoicePdfService.renderInvoicePdf(saved);
        String objectKey = minioStorageService.uploadInvoicePdf(saved.getInvoiceNumber(), pdfBytes);
        saved.setPdfObjectKey(objectKey);

        log.info("Created invoice {} for order {} (total={} {})",
                saved.getInvoiceNumber(), orderId, saved.getTotalAmount(), saved.getCurrency());
        return invoiceRepository.save(saved);
    }

    @Transactional(readOnly = true)
    public Invoice getById(UUID invoiceId) {
        return invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found: " + invoiceId));
    }

    @Transactional(readOnly = true)
    public Invoice getByInvoiceNumber(String invoiceNumber) {
        return invoiceRepository.findByInvoiceNumber(invoiceNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found with number: " + invoiceNumber));
    }

    @Transactional(readOnly = true)
    public Invoice getByOrderId(String orderId) {
        return invoiceRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found for order: " + orderId));
    }

    private static String generateInvoiceNumber() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        return "INV-" + Year.now().getValue() + "-" + suffix;
    }
}
