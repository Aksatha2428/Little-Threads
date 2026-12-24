package com.kidswear.billing.invoice;

import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Stores and retrieves generated invoice PDFs in MinIO (or local filesystem when {@code billing.storage.type=local}).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MinioStorageService {

    private static final String PDF_CONTENT_TYPE = "application/pdf";

    private final BillingStorageProperties properties;
    private final MinioClient minioClient;

    public String uploadInvoicePdf(String invoiceNumber, byte[] pdfBytes) {
        String objectKey = "invoices/" + invoiceNumber + ".pdf";
        if (isLocalStorage()) {
            writeLocal(objectKey, pdfBytes);
            return objectKey;
        }

        try {
            String bucket = properties.getBucket();
            boolean exists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
            if (!exists) {
                minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            }

            try (ByteArrayInputStream stream = new ByteArrayInputStream(pdfBytes)) {
                minioClient.putObject(PutObjectArgs.builder()
                        .bucket(bucket)
                        .object(objectKey)
                        .stream(stream, pdfBytes.length, -1)
                        .contentType(PDF_CONTENT_TYPE)
                        .build());
            }
            log.debug("Uploaded invoice PDF to MinIO bucket={} key={}", bucket, objectKey);
            return objectKey;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to upload invoice PDF to MinIO for " + invoiceNumber, e);
        }
    }

    public byte[] downloadInvoicePdf(String objectKey) {
        if (isLocalStorage()) {
            return readLocal(objectKey);
        }
        try (InputStream stream = minioClient.getObject(GetObjectArgs.builder()
                .bucket(properties.getBucket())
                .object(objectKey)
                .build())) {
            return stream.readAllBytes();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to download invoice PDF from MinIO for key " + objectKey, e);
        }
    }

    private boolean isLocalStorage() {
        return "local".equalsIgnoreCase(properties.getType());
    }

    private void writeLocal(String objectKey, byte[] pdfBytes) {
        try {
            Path target = Path.of(properties.getLocalDir(), objectKey);
            Files.createDirectories(target.getParent());
            Files.write(target, pdfBytes);
            log.debug("Saved invoice PDF locally at {}", target);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to write local invoice PDF for " + objectKey, e);
        }
    }

    private byte[] readLocal(String objectKey) {
        try {
            Path target = Path.of(properties.getLocalDir(), objectKey);
            return Files.readAllBytes(target);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to read local invoice PDF for " + objectKey, e);
        }
    }
}
