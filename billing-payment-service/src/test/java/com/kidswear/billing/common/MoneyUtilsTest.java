package com.kidswear.billing.common;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class MoneyUtilsTest {

    @Test
    void roundUsesHalfUpScaleTwo() {
        assertThat(MoneyUtils.round(new BigDecimal("10.125"))).isEqualByComparingTo("10.13");
        assertThat(MoneyUtils.round(new BigDecimal("10.124"))).isEqualByComparingTo("10.12");
        assertThat(MoneyUtils.round(null)).isEqualByComparingTo("0.00");
    }

    @Test
    void percentageCalculatesAndRoundsToScaleTwo() {
        BigDecimal tax = MoneyUtils.percentage(new BigDecimal("499.00"), new BigDecimal("5.00"));
        assertThat(tax).isEqualByComparingTo("24.95");

        BigDecimal roundedTax = MoneyUtils.percentage(new BigDecimal("100.55"), new BigDecimal("12.00"));
        assertThat(roundedTax).isEqualByComparingTo("12.07");

        assertThat(MoneyUtils.percentage(null, new BigDecimal("12.00"))).isEqualByComparingTo("0.00");
    }

    @Test
    void sumAddsNonNullValuesAndRounds() {
        BigDecimal total = MoneyUtils.sum(
                new BigDecimal("100.105"),
                null,
                new BigDecimal("50.254")
        );
        assertThat(total).isEqualByComparingTo("150.36");
    }
}
