package com.kidswear.billing.invoice;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.kidswear.billing.common.MoneyUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Generates NPCI-compliant UPI payment intent URIs and PNG QR codes for the store owner's account.
 */
@Service
@RequiredArgsConstructor
public class UpiQrService {

    private static final int DEFAULT_QR_SIZE = 280;

    private final BillingUpiProperties upiProperties;

    public String buildUpiPayload(BigDecimal totalAmount, String invoiceNumber) {
        BigDecimal exactTotal = MoneyUtils.round(totalAmount);
        String vpa = encodeParam(upiProperties.getVpa());
        String payeeName = encodeParam(upiProperties.getPayeeName());
        String note = encodeParam(invoiceNumber != null ? invoiceNumber : "");

        return "upi://pay?pa=" + vpa
                + "&pn=" + payeeName
                + "&am=" + exactTotal.toPlainString()
                + "&cu=INR"
                + "&tn=" + note;
    }

    public byte[] generateQrPng(String upiPayload) {
        return generateQrPng(upiPayload, DEFAULT_QR_SIZE);
    }

    public byte[] generateQrPng(String upiPayload, int size) {
        if (upiPayload == null || upiPayload.isBlank()) {
            throw new IllegalArgumentException("upiPayload must not be blank");
        }
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix matrix = writer.encode(
                    upiPayload,
                    BarcodeFormat.QR_CODE,
                    size,
                    size,
                    Map.of(EncodeHintType.MARGIN, 1)
            );
            MatrixToImageWriter.writeToStream(matrix, "PNG", out);
            return out.toByteArray();
        } catch (WriterException | IOException e) {
            throw new IllegalStateException("Failed to generate UPI QR PNG", e);
        }
    }

    private static String encodeParam(String value) {
        String safe = value != null ? value.trim() : "";
        return URLEncoder.encode(safe, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
