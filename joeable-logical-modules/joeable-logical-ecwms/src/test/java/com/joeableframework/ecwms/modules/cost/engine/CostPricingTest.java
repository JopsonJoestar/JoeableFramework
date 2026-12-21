package com.joeableframework.ecwms.modules.cost.engine;

import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.CostFormulaEnum;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostContract;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostRate;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostRateRange;
import com.joeableframework.ecwms.modules.cost.engine.pricing.CostPriceEngine;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CostPricingTest {

    private final CostRate rate = new CostRate();
    private final List<CostRateRange> ranges = List.of(range(0, 100, "10"), range(100, 500, "8"), range(500, null, "6"));

    @Test
    void lowerBoundIsInclusiveAndProgressiveChargesOnlyTheExcess() {
        rate.setFormulaCode(CostFormulaEnum.TIER);
        assertThat(price("150")).isEqualByComparingTo("1200");
        assertThat(price("100")).isEqualByComparingTo("800");
        assertThat(price("500")).isEqualByComparingTo("3000");
        rate.setFormulaCode(CostFormulaEnum.PROGRESSIVE);
        assertThat(price("150")).isEqualByComparingTo("1400");
        assertThat(price("100")).isEqualByComparingTo("1000");
        assertThat(price("510")).isEqualByComparingTo("4260");
    }

    @Test
    void noMinimumForZeroAndOnlyOneCurrencyRounding() {
        rate.setFormulaCode(CostFormulaEnum.STANDARD);
        rate.setMinimumAmount(BigDecimal.valueOf(50));
        rate.setPrice(BigDecimal.TEN);
        assertThat(CostPriceEngine.price(rate, List.of(), BigDecimal.ZERO, 2).amount()).isEqualByComparingTo("0");
        var fee = CostPriceEngine.price(rate, List.of(), BigDecimal.valueOf(2), 2);
        assertThat(fee.amount()).isEqualByComparingTo("50");
        assertThat(fee.minimumAdded()).isEqualByComparingTo("30");
        rate.setMinimumAmount(null);
        rate.setFormulaCode(CostFormulaEnum.PROGRESSIVE);
        var tiny = List.of(range(0, 1, "0.004"), range(1, null, "0.004"));
        assertThat(CostPriceEngine.price(rate, tiny, BigDecimal.valueOf(2), 2).amount()).isEqualByComparingTo("0.01");
        rate.setFormulaCode(CostFormulaEnum.FIXED);
        rate.setPrice(new BigDecimal("75.5"));
        assertThat(CostPriceEngine.price(rate, List.of(), BigDecimal.TEN, 0).amount()).isEqualByComparingTo("76");
    }

    @Test
    void rejectsGapsOverlapsNegativePricesAndUncoveredQuantities() {
        rate.setFormulaCode(CostFormulaEnum.TIER);
        for (var last : List.of(range(9, 20, "1"), range(11, 20, "1"), range(10, 20, "-1"))) {
            assertThatThrownBy(() -> CostPriceEngine.validate(rate, List.of(range(0, 10, "1"), last)))
                    .isInstanceOf(BusinessException.class);
        }
        assertThatThrownBy(() -> CostPriceEngine.price(rate, List.of(range(0, 10, "1")), BigDecimal.TEN, 2))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void contractPeriodsClipToStartEndAndClampEachBoundaryIndependently() {
        var contract = new CostContract();
        contract.setSettlementDay(26);
        contract.setEffectiveStartTime(LocalDate.of(2024, 1, 12).atStartOfDay());
        assertThat(period(contract, "2024-01-13")).isEqualTo(expected("2024-01-12", "2024-01-26"));
        assertThat(period(contract, "2024-01-26")).isEqualTo(expected("2024-01-26", "2024-02-26"));
        contract.setSettlementDay(31);
        assertThat(period(contract, "2024-02-29")).isEqualTo(expected("2024-02-29", "2024-03-31"));
        contract.setEffectiveEndTime(LocalDate.of(2024, 3, 2).atStartOfDay());
        assertThat(period(contract, "2024-03-01")).isEqualTo(expected("2024-02-29", "2024-03-02"));
        assertThatThrownBy(() -> period(contract, "2024-03-02")).isInstanceOf(BusinessException.class);
    }

    private CostPeriod period(CostContract contract, String date) {
        return CostPeriod.of(contract, LocalDate.parse(date));
    }

    private CostPeriod expected(String start, String end) {
        return new CostPeriod(LocalDate.parse(start), LocalDate.parse(end));
    }

    private BigDecimal price(String value) {
        return CostPriceEngine.price(rate, ranges, new BigDecimal(value), 2).amount();
    }

    private CostRateRange range(int start, Integer end, String price) {
        var row = new CostRateRange();
        row.setRangeStart(BigDecimal.valueOf(start));
        row.setRangeEnd(end == null ? null : BigDecimal.valueOf(end));
        row.setPrice(new BigDecimal(price));
        return row;
    }
}
