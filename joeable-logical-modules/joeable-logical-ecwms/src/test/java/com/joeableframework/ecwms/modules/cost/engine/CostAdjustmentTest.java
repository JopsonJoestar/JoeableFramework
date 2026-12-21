package com.joeableframework.ecwms.modules.cost.engine;

import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.CostDirectionEnum;
import com.joeableframework.ecwms.common.enums.CostGenerationEnum;
import com.joeableframework.ecwms.common.enums.CostStatusEnum;
import com.joeableframework.ecwms.common.enums.CostTypeEnum;
import com.joeableframework.ecwms.modules.cost.domain.entity.Cost;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostItem;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostItemRate;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CostAdjustmentTest {

    private CostItem item(String key, String amount) {
        var row = new CostItem();
        row.setBillingKey(key);
        row.setCurrencyCode("142");
        row.setIeTag(CostDirectionEnum.EXPENSE);
        row.setAmount(new BigDecimal(amount));
        row.setGenerationType(CostGenerationEnum.AUTOMATIC);
        return row;
    }

    @Test
    void subtractsEveryPostedDifferenceButPreservesManualCharges() {
        var original = item("K", "5000");
        var manual = item("M", "250");
        manual.setGenerationType(CostGenerationEnum.MANUAL);
        var desired = new CostLine(item("K", "4970"), new CostItemRate(), List.of());
        var result = CostAdjustment.compare(List.of(original, manual), List.of(), List.of(desired));
        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getOriginal()).isSameAs(original);
        assertThat(result.getFirst().getDelta()).isEqualByComparingTo("-30");
        assertThat(CostAdjustment.compare(List.of(original, manual), List.of(item("K", "-40"), item("K", "10")),
                List.of(desired))).isEmpty();
        assertThat(original.getAmount()).isEqualByComparingTo("5000");
    }

    @Test
    void reversesMissingBusinessAndAddsLateEntriesSeparately() {
        var retired = item("prior", "40");
        retired.setCancelTime(LocalDateTime.now());
        var result = CostAdjustment.compare(List.of(retired, item("old", "30")), List.of(),
                List.of(new CostLine(item("new", "65"), new CostItemRate(), List.of())));
        assertThat(result).extracting(CostAdjustment.Difference::getDelta)
                .containsExactly(new BigDecimal("-30"), new BigDecimal("65"));
    }

    @Test
    void expenseReductionKeepsItsDirectionAndOtherCurrenciesAreRejected() {
        var bill = new Cost();
        bill.setIeTag(CostDirectionEnum.EXPENSE);
        bill.setCurrencyCode("142");
        bill.setDecimalPlaces(2);
        bill.setCostType(CostTypeEnum.ADJUSTMENT);
        var reduction = item("K", "-30.00");
        CostProgress.total(bill, List.of(reduction, item("other", "1.25")));
        assertThat(bill.getExpenseAmount()).isEqualByComparingTo("-28.75");
        assertThat(bill.getIncomeAmount()).isZero();
        assertThat(bill.getAdjustAmount()).isEqualByComparingTo("-28.75");
        reduction.setCurrencyCode("502");
        assertThatThrownBy(() -> CostProgress.total(bill, List.of(reduction))).isInstanceOf(BusinessException.class);
    }

    @Test
    void monetaryPrecisionIsLimitedByTheDatabaseBeforeInsert() {
        CostProgress.checkAmount(new BigDecimal("99999999999999.999999"));
        assertThatThrownBy(() -> CostProgress.checkAmount(new BigDecimal("-100000000000000.00")))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void disputeCanReturnToPendingAndConfirmedBillCannotBeEditedOrVoided() {
        var bill = new Cost();
        bill.setCostStatus(CostStatusEnum.DRAFT);
        assertThatThrownBy(() -> CostProgress.advance(bill, CostStatusEnum.CONFIRMED))
                .isInstanceOf(BusinessException.class);
        CostProgress.advance(bill, CostStatusEnum.AUDITED);
        assertThatThrownBy(() -> CostProgress.advance(bill, CostStatusEnum.VOID)).isInstanceOf(BusinessException.class);
        CostProgress.advance(bill, CostStatusEnum.PENDING);
        CostProgress.advance(bill, CostStatusEnum.DISPUTED);
        CostProgress.advance(bill, CostStatusEnum.PENDING);
        CostProgress.advance(bill, CostStatusEnum.CONFIRMED);
        assertThatThrownBy(() -> CostProgress.advance(bill, CostStatusEnum.DRAFT)).isInstanceOf(BusinessException.class);
        assertThat(bill.getCostStatus()).isEqualTo(CostStatusEnum.CONFIRMED);
    }
}
