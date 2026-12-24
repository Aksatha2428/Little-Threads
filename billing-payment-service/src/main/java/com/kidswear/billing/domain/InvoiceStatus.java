package com.kidswear.billing.domain;

/**
 * Lifecycle status of an invoice, aligned with {@code billing.v1.InvoiceStatus}.
 */
public enum InvoiceStatus {
    DRAFT,
    ISSUED,
    PAID,
    VOID;

    public com.kidswear.billing.grpc.v1.InvoiceStatus toProto() {
        return switch (this) {
            case DRAFT -> com.kidswear.billing.grpc.v1.InvoiceStatus.INVOICE_STATUS_DRAFT;
            case ISSUED -> com.kidswear.billing.grpc.v1.InvoiceStatus.INVOICE_STATUS_ISSUED;
            case PAID -> com.kidswear.billing.grpc.v1.InvoiceStatus.INVOICE_STATUS_PAID;
            case VOID -> com.kidswear.billing.grpc.v1.InvoiceStatus.INVOICE_STATUS_VOID;
        };
    }

    public static InvoiceStatus fromProto(com.kidswear.billing.grpc.v1.InvoiceStatus protoStatus) {
        if (protoStatus == null) {
            throw new IllegalArgumentException("InvoiceStatus must not be null");
        }
        return switch (protoStatus) {
            case INVOICE_STATUS_DRAFT -> DRAFT;
            case INVOICE_STATUS_ISSUED -> ISSUED;
            case INVOICE_STATUS_PAID -> PAID;
            case INVOICE_STATUS_VOID -> VOID;
            case INVOICE_STATUS_UNSPECIFIED, UNRECOGNIZED ->
                throw new IllegalArgumentException("Unsupported proto InvoiceStatus: " + protoStatus);
        };
    }
}
