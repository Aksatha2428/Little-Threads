package com.kidswear.billing.invoice;

import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Stores generated invoice PDFs in MinIO (or local filesystem when {@code billing.storage.type=local})
 * and returns the stored object key.
 */
@Service
@Slf4j
public class MinioStorageService {

    private static final String PDF_CONTENT_TYPE = "application/pdf";

    private final BillingStorageProperties properties;
    private final MinioClient minioClient;

    public MinioStorageService(BillingStorageProperties properties) {
        this.properties = properties;
        if ("local".equalsIgnoreCase(properties.getType())) {
            this.minioClient = null;
        } else {
            this.minioClient = MinioClient.builder()
                    .endpoint(properties.getEndpoint())
                    .credentials(properties.getAccessKey(), properties.getSecretKey())
                    .build();
        }
    }

    public String uploadInvoicePdf(String invoiceNumber, byte[] pdfBytes) {
        String objectKey = "invoices/" + invoiceNumber + ".pdf";
        if (minioClient == null) {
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
}
