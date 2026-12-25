package com.kidswear.billing.tax;

import com.kidswear.billing.domain.CustomerType;
import com.kidswear.billing.domain.TaxRule;
import com.kidswear.billing.repo.TaxRuleRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaxCalculationServiceTest {

    @Mock
    private TaxRuleRepository taxRuleRepository;

    @InjectMocks
    private TaxCalculationService taxCalculationService;

    private final LocalDate effectiveDate = LocalDate.of(2026, 12, 24);

    @Test
    void resolvesExactRegionAndCategoryMatch() {
        TaxRule rule = TaxRule.builder()
                .regionCode("19")
                .category("APPAREL")
                .ratePercent(new BigDecimal("5.00"))
                .active(true)
                .effectiveFrom(effectiveDate.minusDays(10))
                .build();
        when(taxRuleRepository.findActiveRule("19", "APPAREL", effectiveDate)).thenReturn(Optional.of(rule));

        BigDecimal rate = taxCalculationService.resolveTaxRate("19", "APPAREL", effectiveDate);
        assertThat(rate).isEqualByComparingTo("5.00");
    }

    @Test
    void fallsBackToRegionDefaultWhenCategoryRuleMissing() {
        TaxRule regionDefault = TaxRule.builder()
                .regionCode("19")
                .category("DEFAULT")
                .ratePercent(new BigDecimal("12.00"))
                .active(true)
                .effectiveFrom(effectiveDate.minusDays(10))
                .build();
        when(taxRuleRepository.findActiveRule("19", "TOYS", effectiveDate)).thenReturn(Optional.empty());
        when(taxRuleRepository.findActiveRule("19", "DEFAULT", effectiveDate)).thenReturn(Optional.of(regionDefault));

        BigDecimal rate = taxCalculationService.resolveTaxRate("19", "TOYS", effectiveDate);
        assertThat(rate).isEqualByComparingTo("12.00");
    }

    @Test
    void fallsBackToGlobalDefaultWhenRegionRuleMissing() {
        TaxRule globalDefault = TaxRule.builder()
                .regionCode("DEFAULT")
                .category("DEFAULT")
                .ratePercent(new BigDecimal("18.00"))
                .active(true)
                .effectiveFrom(effectiveDate.minusDays(10))
                .build();
        when(taxRuleRepository.findActiveRule("27", "FOOTWEAR", effectiveDate)).thenReturn(Optional.empty());
        when(taxRuleRepository.findActiveRule("27", "DEFAULT", effectiveDate)).thenReturn(Optional.empty());
        when(taxRuleRepository.findActiveRule("DEFAULT", "DEFAULT", effectiveDate)).thenReturn(Optional.of(globalDefault));

        BigDecimal rate = taxCalculationService.resolveTaxRate("27", "FOOTWEAR", effectiveDate);
        assertThat(rate).isEqualByComparingTo("18.00");
    }

    @Test
    void fallsBackToZeroWhenNoRulesExist() {
        when(taxRuleRepository.findActiveRule("29", "ACCESSORIES", effectiveDate)).thenReturn(Optional.empty());
        when(taxRuleRepository.findActiveRule("29", "DEFAULT", effectiveDate)).thenReturn(Optional.empty());
        when(taxRuleRepository.findActiveRule("DEFAULT", "DEFAULT", effectiveDate)).thenReturn(Optional.empty());

        TaxCalculationService.TaxBreakdown breakdown = taxCalculationService.calculateLineTax(
                new BigDecimal("1000.00"), "29", "ACCESSORIES", effectiveDate);
        assertThat(breakdown.taxRate()).isEqualByComparingTo("0.00");
        assertThat(breakdown.taxAmount()).isEqualByComparingTo("0.00");
    }

    @Test
    void splitTaxChargesCgstOnlyForB2b() {
        TaxCalculationService.TaxSplit split =
                taxCalculationService.splitTax(new BigDecimal("180.00"), CustomerType.B2B);

        assertThat(split.cgstAmount()).isEqualByComparingTo("180.00");
        assertThat(split.sgstAmount()).isEqualByComparingTo("0.00");
        assertThat(split.totalTax()).isEqualByComparingTo("180.00");
    }

    @Test
    void splitTaxDividesEvenlyBetweenCgstAndSgstForB2c() {
        TaxCalculationService.TaxSplit split =
                taxCalculationService.splitTax(new BigDecimal("24.95"), CustomerType.B2C);

        assertThat(split.cgstAmount()).isEqualByComparingTo("12.48");
        assertThat(split.sgstAmount()).isEqualByComparingTo("12.47");
        assertThat(split.cgstAmount().add(split.sgstAmount())).isEqualByComparingTo("24.95");
    }
}
