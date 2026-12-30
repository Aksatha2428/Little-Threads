package com.ecommerce.orders.util;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

public final class OrderNumberGenerator {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.BASIC_ISO_DATE;

    private OrderNumberGenerator() {
    }

    public static String nextOrderNumber() {
        String date = LocalDate.now(ZoneOffset.UTC).format(DATE_FORMAT);
        String suffix = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return "ORD-" + date + "-" + suffix;
    }

    public static String nextRfqNumber() {
        String date = LocalDate.now(ZoneOffset.UTC).format(DATE_FORMAT);
        String suffix = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return "RFQ-" + date + "-" + suffix;
    }
}
