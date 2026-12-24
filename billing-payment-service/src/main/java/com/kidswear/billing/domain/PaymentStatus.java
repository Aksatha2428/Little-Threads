package com.kidswear.billing.domain;

/**
 * Lifecycle status of a payment, aligned with {@code billing.v1.PaymentStatus}.
 */
public enum PaymentStatus {
    PENDING,
    SUCCEEDED,
    FAILED,
    REFUNDED;

    public com.kidswear.billing.grpc.v1.PaymentStatus toProto() {
        return switch (this) {
            case PENDING -> com.kidswear.billing.grpc.v1.PaymentStatus.PAYMENT_STATUS_PENDING;
            case SUCCEEDED -> com.kidswear.billing.grpc.v1.PaymentStatus.PAYMENT_STATUS_SUCCEEDED;
            case FAILED -> com.kidswear.billing.grpc.v1.PaymentStatus.PAYMENT_STATUS_FAILED;
            case REFUNDED -> com.kidswear.billing.grpc.v1.PaymentStatus.PAYMENT_STATUS_REFUNDED;
        };
    }

    public static PaymentStatus fromProto(com.kidswear.billing.grpc.v1.PaymentStatus protoStatus) {
        if (protoStatus == null) {
            throw new IllegalArgumentException("PaymentStatus must not be null");
        }
        return switch (protoStatus) {
            case PAYMENT_STATUS_PENDING -> PENDING;
            case PAYMENT_STATUS_SUCCEEDED -> SUCCEEDED;
            case PAYMENT_STATUS_FAILED -> FAILED;
            case PAYMENT_STATUS_REFUNDED -> REFUNDED;
            case PAYMENT_STATUS_UNSPECIFIED, UNRECOGNIZED ->
                throw new IllegalArgumentException("Unsupported proto PaymentStatus: " + protoStatus);
        };
    }
}
