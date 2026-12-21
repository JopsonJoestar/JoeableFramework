package com.joeableframework.ecwms.modules.cost.engine.rent;

import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.ChargeScopeEnum;
import com.joeableframework.ecwms.common.enums.CostBasisEnum;
import com.joeableframework.ecwms.common.enums.CostDirectionEnum;
import com.joeableframework.ecwms.common.enums.CostFormulaEnum;
import com.joeableframework.ecwms.common.enums.CostRateCodeEnum;
import com.joeableframework.ecwms.common.enums.MinimumCycleEnum;
import com.joeableframework.ecwms.common.enums.RentMethodEnum;
import com.joeableframework.ecwms.common.enums.RentStartEnum;
import com.joeableframework.ecwms.common.enums.StockChangeEnum;
import com.joeableframework.ecwms.common.enums.UnitTypeEnum;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Currency;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Unit;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.basedata.service.IUnitService;
import com.joeableframework.ecwms.modules.cost.convert.CostRentDayConvert;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.RentBasis;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.RentRow;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostContract;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostContractRate;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostRate;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostRentDay;
import com.joeableframework.ecwms.modules.cost.engine.CostContext;
import com.joeableframework.ecwms.modules.cost.engine.CostMeasure;
import com.joeableframework.ecwms.modules.cost.engine.CostPeriod;
import com.joeableframework.ecwms.modules.cost.engine.CostTariff;
import com.joeableframework.ecwms.modules.cost.service.ICostRentDayService;
import com.joeableframework.ecwms.modules.locner.guard.LocnerCountGuard;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockRentMovement;
import com.joeableframework.ecwms.modules.stock.ledger.StockLedger;
import com.joeableframework.ecwms.modules.stock.service.IStockEventService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RentEngineTest {

    private static final LocalDate FIRST = LocalDate.of(2024, 1, 1);
    private final JsonMapper mapper = JsonMapper.builder().build();
    private final IStockEventService stockEventService = mock(IStockEventService.class);
    private final IUnitService units = mock(IUnitService.class);
    private final RentEngine engine = new RentEngine(stockEventService, mock(LocnerCountGuard.class),
            new CostMeasure(units, null), new StockLedger(null, null, null, null, mapper), mapper);
    private final CostContract contract = new CostContract();
    private final CostRate rate = new CostRate();
    private final Warehouse warehouse = new Warehouse();
    private CostContext context;

    @BeforeEach
    void configure() {
        contract.setCostContractId("contract");
        contract.setIeTag(CostDirectionEnum.INCOME);
        contract.setEffectiveStartTime(FIRST.atStartOfDay());
        contract.setWarehouseId("wh");
        contract.setEntrusterId("entruster");
        contract.setRentMethod(RentMethodEnum.CLOSING);
        contract.setRentStart(RentStartEnum.RECEIPT);
        contract.setSettlementDay(1);
        contract.setFreeDays(0);
        warehouse.setTimeZone(ZoneId.systemDefault().getId());
        rate.setCostRateCode(CostRateCodeEnum.RENT);
        rate.setBusinessNodes("[\"STORAGE\"]");
        rate.setEffectiveStartTime(FIRST.atStartOfDay());
        rate.setCostBasis(CostBasisEnum.QUANTITY);
        rate.setCostUnit("007");
        rate.setFormulaCode(CostFormulaEnum.STANDARD);
        rate.setPrice(BigDecimal.ONE);
        rate.setChargeScope(ChargeScopeEnum.EVENT);
        rate.setMinimumCycle(MinimumCycleEnum.DAILY);
        var link = new CostContractRate();
        link.setCostContractRateId("link");
        link.setRatePriority(1);
        var tariff = new CostTariff(contract, link, rate, List.of());
        var currency = new Currency();
        currency.setDecimalPlaces(2);
        context = new CostContext(contract, warehouse, currency, List.of(tariff), List.of(tariff));
    }

    @Test
    void businessDayOfLateLoadAndPeakAcrossOrigins() {
        var first = movement("A", "one", StockChangeEnum.RECEIVE, 0, 9, 100);
        var loaded = movement("A", "two", StockChangeEnum.LOAD, 1, 8, -40);
        loaded.setLoadTime(FIRST.atTime(13, 0));
        var second = movement("B", "three", StockChangeEnum.RECEIVE, 0, 16, 30);
        movements(first, second, loaded);
        var days = calculate(0, 2);
        var day = days.getFirst();
        assertThat(day.getClosingValue()).isEqualByComparingTo("90");
        assertThat(day.getOccupiedValue()).isEqualByComparingTo("130");
        assertThat(day.getBillablePeak()).isEqualByComparingTo("100");
        assertThat(day.getPeakEventId()).isEqualTo("one");
        assertThat(day.getCostValue()).isEqualByComparingTo("90");
        assertThat(days.getLast().getOpeningValue()).isEqualByComparingTo("90");
        assertThat(days.getLast().getOccupiedValue()).isEqualByComparingTo("90");
        assertThat(days.getLast().getBillablePeak()).isEqualByComparingTo("90");
        var snapshot = mapper.readValue(day.getBasisSnapshot(), RentBasis.class);
        assertThat(snapshot.getEvents().get(1).getBusinessTime()).isEqualTo(loaded.getLoadTime());
        assertThat(snapshot.getEvents().get(1).getEventTime()).isEqualTo(loaded.getEventTime());
        assertThat(Mappers.getMapper(CostRentDayConvert.class).toRow(day, snapshot).getAmount()).isEqualByComparingTo("90");
        contract.setRentMethod(RentMethodEnum.PEAK);
        assertThat(calculate(0, 1).getFirst().getCostValue()).isEqualByComparingTo("100");
        contract.setRentMethod(RentMethodEnum.OCCUPIED);
        assertThat(calculate(0, 1).getFirst().getCostValue()).isEqualByComparingTo("130");
    }

    @Test
    void sourcesMatureSeparatelyWithoutEventsAndPeriodMinimumOnlyAppliesOnce() {
        contract.setFreeDays(3);
        rate.setChargeScope(ChargeScopeEnum.PERIOD);
        rate.setMinimumCycle(MinimumCycleEnum.PERIOD);
        rate.setMinimumAmount(BigDecimal.valueOf(350));
        movements(movement("A", "one", StockChangeEnum.RECEIVE, 0, 9, 100),
                movement("B", "two", StockChangeEnum.GAIN, 2, 10, 80));
        var days = calculate(4, 6);
        assertThat(days.getFirst().getOpeningValue()).isEqualByComparingTo("180");
        assertThat(days.getFirst().getFreeValue()).isEqualByComparingTo("80");
        assertThat(days.getFirst().getCostValue()).isEqualByComparingTo("100");
        assertThat(days.getLast().getMaturedValue()).isEqualByComparingTo("80");
        assertThat(days.getLast().getCostValue()).isEqualByComparingTo("180");
        var period = mapper.readValue(days.getLast().getBasisSnapshot(), RentBasis.class);
        assertThat(period.getPricingValue()).isEqualByComparingTo("280");
        assertThat(period.getAmount()).isEqualByComparingTo("350");
        contract.setRentStart(RentStartEnum.NEXT);
        assertThat(calculate(5, 6).getFirst().getCostValue()).isEqualByComparingTo("100");
    }

    @Test
    void mixedWeightsUseFixedConversionAndCarriedBalances() {
        var kilogram = new Unit();
        kilogram.setUnitId("kg");
        kilogram.setUnitType(UnitTypeEnum.W);
        kilogram.setUnitCode("035");
        kilogram.setConversionRate(BigDecimal.ONE);
        var ton = new Unit();
        ton.setUnitType(UnitTypeEnum.W);
        ton.setBaseUnitId("kg");
        ton.setUnitCode("070");
        ton.setConversionRate(BigDecimal.valueOf(1000));
        when(units.list(any())).thenReturn(List.of(kilogram, ton));
        rate.setCostBasis(CostBasisEnum.GROSS);
        rate.setCostUnit("070");
        var a = movement("A", "one", StockChangeEnum.RECEIVE, 0, 9, 1);
        var b = movement("B", "two", StockChangeEnum.RECEIVE, 0, 10, 2);
        a.setWeightUnit("035");
        a.setDeltaGrossWeight(BigDecimal.valueOf(500));
        b.setWeightUnit("070");
        b.setDeltaGrossWeight(BigDecimal.valueOf(2));
        movements(a, b);
        var rows = calculate(0, 2);
        assertThat(rows.getFirst().getCostValue()).isEqualByComparingTo("2.5");
        assertThat(rows.getLast().getOpeningValue()).isEqualByComparingTo("2.5");
    }

    @Test
    void recalculationCarriesStockButReappliesPeriodPricingAtEachBoundary() {
        rate.setChargeScope(ChargeScopeEnum.PERIOD);
        rate.setMinimumCycle(MinimumCycleEnum.PERIOD);
        rate.setMinimumAmount(BigDecimal.TEN);
        movements(movement("A", "one", StockChangeEnum.RECEIVE, 30, 9, 3));
        var rows = calculate(30, 33);
        var first = mapper.readValue(rows.getFirst().getBasisSnapshot(), RentBasis.class);
        var next = mapper.readValue(rows.getLast().getBasisSnapshot(), RentBasis.class);
        assertThat(first.getPricingValue()).isEqualByComparingTo("3");
        assertThat(next.getPricingValue()).isEqualByComparingTo("6");
        assertThat(first.getAmount()).isEqualByComparingTo("10");
        assertThat(next.getAmount()).isEqualByComparingTo("10");
    }

    @Test
    void palletDeduplicationAndInternalMoveAreAtomic() {
        rate.setCostBasis(CostBasisEnum.PALLET);
        var one = movement("A", "received", StockChangeEnum.RECEIVE, 0, 9, 10);
        var two = movement("B", "received", StockChangeEnum.RECEIVE, 0, 9, 15);
        var out = movement("A", "move", StockChangeEnum.REMOVE, 0, 10, -10);
        var in = movement("A", "move", StockChangeEnum.PLACE, 0, 10, 10);
        movements(one, two, out, in);
        assertThat(calculate(0, 1).getFirst().getPeakValue()).isEqualByComparingTo("1");
        in.setPalletNo("new");
        var split = calculate(0, 1).getFirst();
        assertThat(split.getClosingValue()).isEqualByComparingTo("2");
        assertThat(split.getPalletDeltaValue()).isEqualByComparingTo("1");
        one.setPalletNo(null);
        assertThatThrownBy(() -> calculate(0, 1)).isInstanceOf(BusinessException.class);
    }

    @Test
    void storageExpenseWithoutConfirmedServiceProviderCannotBeGenerated() {
        contract.setIeTag(CostDirectionEnum.EXPENSE);
        assertThatThrownBy(() -> calculate(0, 1)).isInstanceOf(BusinessException.class).hasMessageContaining("服务商");
    }

    @Test
    void illegalBasisAndMissingBusinessTimeAreRejected() {
        rate.setCostBasis(CostBasisEnum.GROSS);
        movements(movement("A", "one", StockChangeEnum.RECEIVE, 0, 9, 10));
        assertThatThrownBy(() -> calculate(0, 1)).isInstanceOf(BusinessException.class);
        movements(movement("A", "one", StockChangeEnum.LOAD, 0, 9, -10));
        assertThatThrownBy(() -> calculate(0, 1)).isInstanceOf(BusinessException.class);
    }

    @Test
    void readsPriorSourcesInLocalTimeAndExcludesFutureDays() {
        warehouse.setTimeZone("America/New_York");
        var receipt = movement("A", "one", StockChangeEnum.RECEIVE, 1, 1, 15);
        var time = FIRST.plusDays(1).atTime(1, 0).atZone(ZoneId.of("UTC"))
                .withZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
        receipt.setReceiveTime(time);
        receipt.setEventTime(time);
        movements(receipt);
        assertThat(calculate(0, 1).getFirst().getClosingValue()).isEqualByComparingTo("15");
        assertThat(engine.calculate(context, new CostPeriod(LocalDate.now().plusDays(2), LocalDate.now().plusDays(3)))).isEmpty();
    }

    @Test
    void unchangedDayReusesVersionAndChangedDayAppendsOnlyOneRow() {
        movements(movement("A", "one", StockChangeEnum.RECEIVE, 0, 9, 10));
        var before = calculate(0, 2);
        var prior = new RentRow();
        prior.setCostRentDayId("persisted");
        prior.setCostContractRateId("link");
        prior.setRevisionNo(3);
        prior.setRentDate(FIRST);
        prior.setCalculationHash(before.getFirst().getCalculationHash());
        var other = new RentRow();
        other.setCostContractRateId("link");
        other.setRevisionNo(2);
        other.setRentDate(FIRST.plusDays(1));
        other.setCalculationHash("different");
        var service = mock(ICostRentDayService.class);
        when(service.listLatest(any())).thenReturn(List.of(prior, other));
        when(service.save(any())).thenReturn(true);
        var rows = calculate(0, 2);
        new RentVersions(service).save(rows);
        assertThat(rows.getFirst().getCostRentDayId()).isEqualTo("persisted");
        assertThat(rows.getFirst().getRevisionNo()).isEqualTo(3);
        assertThat(rows.getLast().getRevisionNo()).isEqualTo(3);
        verify(service).save(rows.getLast());
    }

    private StockRentMovement movement(String source, String event, StockChangeEnum type, int days, int hour, int amount) {
        var line = new StockRentMovement();
        line.setChangeType(type);
        line.setStockEventId(event);
        line.setStockOriginId(source);
        line.setDeltaQty(BigDecimal.valueOf(amount));
        line.setPalletNo("PL001");
        line.setQtyUnit("007");
        line.setEventTime(FIRST.plusDays(days).atTime(hour, 0));
        line.setReceiveTime(line.getEventTime());
        return line;
    }

    private void movements(StockRentMovement... entries) {
        when(stockEventService.listRentMovements(any(), any(), any(), any(), anyBoolean())).thenReturn(List.of(entries));
    }

    private List<CostRentDay> calculate(int start, int end) {
        return engine.calculate(context, new CostPeriod(FIRST.plusDays(start), FIRST.plusDays(end)));
    }
}
