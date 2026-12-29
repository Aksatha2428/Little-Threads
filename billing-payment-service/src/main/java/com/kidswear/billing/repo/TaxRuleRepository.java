package com.kidswear.billing.repo;

import com.kidswear.billing.domain.TaxRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public interface TaxRuleRepository extends JpaRepository<TaxRule, UUID> {

    @Query("""
            SELECT t FROM TaxRule t
            WHERE t.regionCode = :regionCode
              AND t.category = :category
              AND t.active = true
              AND t.effectiveFrom <= :effectiveFrom
            ORDER BY t.effectiveFrom DESC
            LIMIT 1
            """)
    Optional<TaxRule> findActiveRule(
            @Param("regionCode") String regionCode,
            @Param("category") String category,
            @Param("effectiveFrom") LocalDate effectiveFrom
    );
}
