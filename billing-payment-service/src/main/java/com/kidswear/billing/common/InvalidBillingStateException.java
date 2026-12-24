package com.kidswear.billing.common;

public class InvalidBillingStateException extends RuntimeException {
    public InvalidBillingStateException(String message) {
        super(message);
    }
}
