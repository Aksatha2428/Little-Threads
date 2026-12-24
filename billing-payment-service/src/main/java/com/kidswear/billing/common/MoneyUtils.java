package com.kidswear.billing.common;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Currency-safe {@link BigDecimal} rounding and arithmetic helpers (scale 2, {@link RoundingMode#HALF_UP}).
 */
public final class MoneyUtils {

    public static final int SCALE = 2;
    public static final RoundingMode ROUNDING_MODE = RoundingMode.HALF_UP;
    private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);

    private MoneyUtils() {
    }

    public static BigDecimal round(BigDecimal amount) {
        if (amount == null) {
            return BigDecimal.ZERO.setScale(SCALE, ROUNDING_MODE);
        }
        return amount.setScale(SCALE, ROUNDING_MODE);
    }

    public static BigDecimal percentage(BigDecimal base, BigDecimal ratePercent) {
        if (base == null || ratePercent == null) {
            return round(BigDecimal.ZERO);
        }
        return base.multiply(ratePercent).divide(ONE_HUNDRED, SCALE, ROUNDING_MODE);
    }

    public static BigDecimal sum(BigDecimal... values) {
        BigDecimal total = BigDecimal.ZERO;
        if (values != null) {
            for (BigDecimal value : values) {
                if (value != null) {
                    total = total.add(value);
                }
            }
        }
        return round(total);
    }
}
