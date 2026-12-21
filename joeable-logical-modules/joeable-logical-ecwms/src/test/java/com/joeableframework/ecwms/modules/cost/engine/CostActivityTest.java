package com.joeableframework.ecwms.modules.cost.engine;

import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.ChargeScopeEnum;
import com.joeableframework.ecwms.common.enums.CostBasisEnum;
import com.joeableframework.ecwms.common.enums.CostDirectionEnum;
import com.joeableframework.ecwms.common.enums.CostFormulaEnum;
import com.joeableframework.ecwms.common.enums.CostNodeEnum;
import com.joeableframework.ecwms.common.enums.CostRateCodeEnum;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Currency;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostContract;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostContractRate;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostRate;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobReviewItemService;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockChargeActivity;
import com.joeableframework.ecwms.modules.stock.service.IStockEventItemService;
import com.joeableframework.ecwms.modules.stock.service.StockLedger;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CostActivityTest {

    private final LocalDate first = LocalDate.of(2025, 1, 1);
    private final CostPeriod period = new CostPeriod(first, first.plusMonths(1));
    private final IStockEventItemService events = mock(IStockEventItemService.class);
    private final JsonMapper mapper = JsonMapper.builder().build();
    private final WorkCharges charges = new WorkCharges(events, mock(ILocoutJobReviewItemService.class), new CostMeasure(null, null),
            new ChargeLineFactory(mapper, new StockLedger(null, null, null, null, mapper)));
    private final List<CostLine> lines = new ArrayList<>();
    private final List<String> errors = new ArrayList<>();
    private final CostTariff base = tariff("common", null, CostRateCodeEnum.ORDER);

    @Test
    void unmatchedAndPendingJobsRemainVisibleWithoutBlockingMatchedWork() {
        var unmatched = row("E", "5", 100);
        unmatched.setNode(CostNodeEnum.PICKING);
        when(events.listChargeActivities("W", "E")).thenReturn(List.of(row("A", "1", 50), row("D", "2", 7), unmatched));
        var sources = charges.calculate(context(base), period, lines, errors);
        assertThat(errors).isEmpty();
        assertThat(lines).hasSize(1);
        assertThat(sources).hasSize(3);
        assertThat(sources.getFirst().getMatched()).containsExactly(CostRateCodeEnum.ORDER);
        assertThat(sources.get(1).getPending()).isTrue();
        assertThat(sources.get(2).getMatched()).isEmpty();
        assertThat(sources.get(2).getPending()).isFalse();
    }

    @Test
    void ticketsBelongToCompletedJobsRegardlessOfSplitLoads() {
        when(events.listChargeActivities("W", "E")).thenReturn(List.of(row("A", "1", 60), row("A", "2", 40),
                row("B", "3", 1), row("C", "3", 1), row("D", "4", 1)));
        charges.calculate(context(base), period, lines, errors);
        assertThat(errors).isEmpty();
        assertThat(lines).extracting(it -> it.item().getLocJobId()).containsExactly("A", "B", "C");
        assertThat(lines.stream().map(it -> it.item().getAmount()).reduce(BigDecimal.ZERO, BigDecimal::add))
                .isEqualByComparingTo("6");
        assertThat(lines).extracting(it -> it.item().getBillingKey()).doesNotHaveDuplicates();
    }

    @Test
    void wholeJobIncludesEarlierPeriodAndEventMinimumIsAppliedOncePerLoad() {
        var earlier = row("A", "1", 60);
        earlier.setBusinessTime(first.minusDays(1).atStartOfDay());
        when(events.listChargeActivities("W", "E")).thenReturn(List.of(earlier, row("A", "2", 10), row("A", "2", 30)));
        base.rate().setCostBasis(CostBasisEnum.QUANTITY);
        base.rate().setCostUnit("007");
        base.rate().setMinimumAmount(BigDecimal.valueOf(90));
        charges.calculate(context(base), period, lines, errors);
        assertThat(lines.getFirst().item().getAmount()).isEqualByComparingTo("200");
        lines.clear();
        base.rate().setChargeScope(ChargeScopeEnum.EVENT);
        charges.calculate(context(base), period, lines, errors);
        assertThat(lines).hasSize(1);
        assertThat(lines.getFirst().item().getAmount()).isEqualByComparingTo("90");
        assertThat(lines.getFirst().item().getCostValue()).isEqualByComparingTo("40");
    }

    @Test
    void ownerZeroRateWinsOnlyItsOwnCodeAndTiesAreRejected() {
        var owner = tariff("special", "S", CostRateCodeEnum.ORDER);
        owner.rate().setPrice(BigDecimal.ZERO);
        var other = tariff("common", null, CostRateCodeEnum.LOADING);
        assertThat(select(context(base, owner, other))).containsExactly(other);
        assertThat(select(context(owner, base, other))).containsExactly(owner);
        var ambiguous = tariff("another", "S", CostRateCodeEnum.ORDER);
        assertThatThrownBy(() -> select(context(owner, ambiguous))).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> select(context(base, tariff("common", null, CostRateCodeEnum.ORDER))))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void serviceExpenseRequiresTheActualProvider() {
        base.contract().setIeTag(CostDirectionEnum.EXPENSE);
        base.contract().setServiceRole("CARRIER");
        var correct = row("C", "2", 5);
        correct.setCarrierId("customer");
        var other = row("B", "3", 6);
        other.setCarrierId("other");
        when(events.listChargeActivities("W", "E")).thenReturn(List.of(row("A", "1", 4), correct, other));
        charges.calculate(context(base), period, lines, errors);
        assertThat(errors).hasSize(1);
        assertThat(lines).extracting(it -> it.item().getLocJobId()).containsExactly("C");
    }

    private List<CostTariff> select(CostContext context) {
        return ContractMatch.select(context, CostNodeEnum.LOADING, first.atStartOfDay(), "S", null, false, null, null);
    }

    private StockChargeActivity row(String id, String event, int value) {
        var row = new StockChargeActivity();
        row.setNode(CostNodeEnum.LOADING);
        row.setBusinessTime(first.atTime(10, 0));
        row.setJobId(id);
        row.setJobNo(id);
        row.setJobStatus("D".equals(id) ? 65 : 70);
        row.setShipperId("S");
        row.setSkuId("item");
        row.setQtyUnit("007");
        row.setQty(BigDecimal.valueOf(value));
        row.setEventId(event);
        return row;
    }

    private CostContext context(CostTariff target, CostTariff... others) {
        var all = new ArrayList<>(List.of(others));
        all.add(target);
        var warehouse = new Warehouse();
        warehouse.setTimeZone("Asia/Shanghai");
        var currency = new Currency();
        currency.setDecimalPlaces(2);
        return new CostContext(target.contract(), warehouse, currency, List.of(target), all);
    }

    private CostTariff tariff(String contractId, String shipperId, CostRateCodeEnum code) {
        var contract = new CostContract();
        contract.setCostContractId(contractId);
        contract.setEffectiveStartTime(first.atStartOfDay());
        contract.setWarehouseId("W");
        contract.setEntrusterId("E");
        contract.setShipperId(shipperId);
        contract.setIeTag(CostDirectionEnum.INCOME);
        contract.setCostCustomerId("customer");
        var link = new CostContractRate();
        link.setCostContractId(contractId);
        link.setCostContractRateId(contractId + code.getCode());
        link.setRatePriority(10);
        var rate = new CostRate();
        rate.setEffectiveStartTime(first.atStartOfDay());
        rate.setCostRateCode(code);
        rate.setCostBasis(CostBasisEnum.ORDER);
        rate.setChargeScope(ChargeScopeEnum.JOB);
        rate.setBusinessNodes("[\"LOADING\"]");
        rate.setFormulaCode(CostFormulaEnum.STANDARD);
        rate.setPrice(BigDecimal.valueOf(2));
        return new CostTariff(contract, link, rate, List.of());
    }
}
