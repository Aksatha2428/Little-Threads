package com.kidswear.billing.tax;

import com.kidswear.billing.common.MoneyUtils;
import com.kidswear.billing.domain.TaxRule;
import com.kidswear.billing.repo.TaxRuleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

/**
 * Resolves applicable GST/tax rates from {@link TaxRuleRepository} and computes per-item and total tax amounts.
 */
@Service
@RequiredArgsConstructor
public class TaxCalculationService {

    public static final String DEFAULT_CATEGORY = "DEFAULT";
    public static final String DEFAULT_REGION = "DEFAULT";
    private static final BigDecimal ZERO_RATE = MoneyUtils.round(BigDecimal.ZERO);

    private final TaxRuleRepository taxRuleRepository;

    public record TaxBreakdown(BigDecimal taxRate, BigDecimal taxAmount) {
    }

    /**
     * Resolves the active tax rate percentage for the given region, category, and effective date.
     * Falls back to {@code DEFAULT} category in the same region, then {@code DEFAULT} region/category,
     * and finally {@code 0.00} if no rule is configured.
     */
    @Transactional(readOnly = true)
    public BigDecimal resolveTaxRate(String regionCode, String category, LocalDate effectiveDate) {
        LocalDate date = effectiveDate != null ? effectiveDate : LocalDate.now();
        String region = hasText(regionCode) ? regionCode.trim() : DEFAULT_REGION;

        if (hasText(category)) {
            Optional<TaxRule> exact = taxRuleRepository.findActiveRule(region, category.trim(), date);
            if (exact.isPresent()) {
                return MoneyUtils.round(exact.get().getRatePercent());
            }
        }

        Optional<TaxRule> regionDefault = taxRuleRepository.findActiveRule(region, DEFAULT_CATEGORY, date);
        if (regionDefault.isPresent()) {
            return MoneyUtils.round(regionDefault.get().getRatePercent());
        }

        if (!DEFAULT_REGION.equals(region)) {
            Optional<TaxRule> globalDefault = taxRuleRepository.findActiveRule(DEFAULT_REGION, DEFAULT_CATEGORY, date);
            if (globalDefault.isPresent()) {
                return MoneyUtils.round(globalDefault.get().getRatePercent());
            }
        }

        return ZERO_RATE;
    }

    @Transactional(readOnly = true)
    public TaxBreakdown calculateLineTax(
            BigDecimal taxableAmount,
            String regionCode,
            String category,
            LocalDate effectiveDate
    ) {
        BigDecimal rate = resolveTaxRate(regionCode, category, effectiveDate);
        return calculateLineTax(taxableAmount, rate);
    }

    public TaxBreakdown calculateLineTax(BigDecimal taxableAmount, BigDecimal taxRate) {
        BigDecimal normalizedRate = taxRate != null ? MoneyUtils.round(taxRate) : ZERO_RATE;
        BigDecimal taxAmount = MoneyUtils.percentage(taxableAmount, normalizedRate);
        return new TaxBreakdown(normalizedRate, taxAmount);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
