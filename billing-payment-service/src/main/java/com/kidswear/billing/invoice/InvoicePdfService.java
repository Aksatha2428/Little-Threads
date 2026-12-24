package com.kidswear.billing.invoice;

import com.kidswear.billing.common.MoneyUtils;
import com.kidswear.billing.domain.Invoice;
import com.kidswear.billing.domain.InvoiceItem;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * Renders an {@link Invoice} and its {@link InvoiceItem}s as a PDF byte array using OpenPDF.
 */
@Service
@RequiredArgsConstructor
public class InvoicePdfService {

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'UTC'").withZone(ZoneOffset.UTC);

    private final BillingSellerProperties sellerProperties;

    public byte[] renderInvoicePdf(Invoice invoice) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(document, out);
            document.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, Color.BLACK);
            Font headingFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.BLACK);
            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.DARK_GRAY);

            document.add(new Paragraph("TAX INVOICE", titleFont));
            document.add(new Paragraph(sellerProperties.getName(), headingFont));
            if (hasText(sellerProperties.getAddress())) {
                document.add(new Paragraph(sellerProperties.getAddress(), bodyFont));
            }
            if (hasText(sellerProperties.getGstin())) {
                document.add(new Paragraph("GSTIN: " + sellerProperties.getGstin()
                        + (hasText(sellerProperties.getStateCode()) ? " | State: " + sellerProperties.getStateCode() : ""), bodyFont));
            }
            document.add(new Paragraph(" ", bodyFont));

            document.add(new Paragraph("Invoice Number: " + invoice.getInvoiceNumber(), headingFont));
            document.add(new Paragraph("Order ID: " + invoice.getOrderId(), bodyFont));
            document.add(new Paragraph("Customer ID: " + invoice.getCustomerId()
                    + (hasText(invoice.getCustomerStateCode()) ? " | State: " + invoice.getCustomerStateCode() : ""), bodyFont));
            if (invoice.getCreatedAt() != null) {
                document.add(new Paragraph("Issued At: " + DATE_FORMATTER.format(invoice.getCreatedAt()), bodyFont));
            }
            document.add(new Paragraph("Status: " + invoice.getStatus(), bodyFont));
            document.add(new Paragraph(" ", bodyFont));

            PdfPTable table = new PdfPTable(6);
            table.setWidthPercentage(100);
            table.setWidths(new float[]{1.4f, 2.8f, 0.8f, 1.3f, 1.0f, 1.4f});

            addHeaderCell(table, "SKU", headingFont);
            addHeaderCell(table, "Description", headingFont);
            addHeaderCell(table, "Qty", headingFont);
            addHeaderCell(table, "Unit Price", headingFont);
            addHeaderCell(table, "Tax %", headingFont);
            addHeaderCell(table, "Line Total", headingFont);

            String currency = invoice.getCurrency() != null ? invoice.getCurrency() : "INR";
            for (InvoiceItem item : invoice.getItems()) {
                table.addCell(new Phrase(item.getSku(), bodyFont));
                table.addCell(new Phrase(item.getDescription(), bodyFont));
                table.addCell(new Phrase(String.valueOf(item.getQuantity()), bodyFont));
                table.addCell(new Phrase(currency + " " + MoneyUtils.round(item.getUnitPrice()), bodyFont));
                table.addCell(new Phrase(MoneyUtils.round(item.getTaxRate()) + "%", bodyFont));
                table.addCell(new Phrase(currency + " " + MoneyUtils.round(item.getLineTotal()), bodyFont));
            }
            document.add(table);

            document.add(new Paragraph(" ", bodyFont));
            document.add(new Paragraph("Subtotal: " + currency + " " + MoneyUtils.round(invoice.getSubtotal()), bodyFont));
            document.add(new Paragraph("Tax: " + currency + " " + MoneyUtils.round(invoice.getTaxAmount()), bodyFont));
            document.add(new Paragraph("Shipping: " + currency + " " + MoneyUtils.round(invoice.getShippingAmount()), bodyFont));
            document.add(new Paragraph("Total: " + currency + " " + MoneyUtils.round(invoice.getTotalAmount()), headingFont));

            document.close();
            return out.toByteArray();
        } catch (DocumentException | java.io.IOException e) {
            throw new IllegalStateException("Failed to render PDF for invoice " + invoice.getInvoiceNumber(), e);
        }
    }

    private static void addHeaderCell(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(new Color(240, 240, 240));
        cell.setPadding(5);
        table.addCell(cell);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
