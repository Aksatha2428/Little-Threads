package com.kidswear.billing.invoice;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class UpiQrServiceTest {

    @Test
    void buildUpiPayloadIncludesOwnerVpaAndExactAmount() {
        BillingUpiProperties props = new BillingUpiProperties();
        props.setVpa("littlethreads@upi");
        props.setPayeeName("Little Threads");

        UpiQrService service = new UpiQrService(props);
        String uri = service.buildUpiPayload(new BigDecimal("2632.73"), "INV-2026-UPI01");

        assertThat(uri)
                .startsWith("upi://pay?")
                .contains("pa=littlethreads%40upi")
                .contains("pn=Little%20Threads")
                .contains("am=2632.73")
                .contains("cu=INR")
                .contains("tn=INV-2026-UPI01");
    }

    @Test
    void generateQrPngProducesValidPngBytes() {
        BillingUpiProperties props = new BillingUpiProperties();
        UpiQrService service = new UpiQrService(props);

        String uri = service.buildUpiPayload(new BigDecimal("500.00"), "INV-2026-UPI02");
        byte[] png = service.generateQrPng(uri);

        assertThat(png).hasSizeGreaterThan(100);
        // PNG magic header: 89 50 4E 47
        assertThat(png[0]).isEqualTo((byte) 0x89);
        assertThat(png[1]).isEqualTo((byte) 0x50);
        assertThat(png[2]).isEqualTo((byte) 0x4E);
        assertThat(png[3]).isEqualTo((byte) 0x47);
    }
}
