package com.joeableframework.ecwms.modules.rule.engine;

import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.ExpiryTypeEnum;
import com.joeableframework.ecwms.common.enums.MissingExpiryPolicyEnum;
import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import com.joeableframework.ecwms.common.enums.RuleCodeEnum;
import com.joeableframework.ecwms.common.enums.StockStageEnum;
import com.joeableframework.ecwms.common.enums.WareZoneModeEnum;
import com.joeableframework.ecwms.common.enums.WareZoneTypeEnum;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Pack;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Sku;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Unit;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareBin;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareZone;
import com.joeableframework.ecwms.modules.rule.catalog.PickRuleCatalog;
import com.joeableframework.ecwms.modules.rule.catalog.PutRuleCatalog;
import com.joeableframework.ecwms.modules.rule.catalog.WaveRuleCatalog;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.BinOccupancy;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.OrderSample;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleSimulateParam;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleStepParam;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.StockSample;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.Allocation;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.Candidate;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.RuleRow;
import com.joeableframework.ecwms.modules.rule.engine.pick.PickRuleEngine;
import com.joeableframework.ecwms.modules.rule.engine.put.PutRuleEngine;
import com.joeableframework.ecwms.modules.rule.engine.wave.WaveRuleEngine;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RuleEngineTest {

    private final LocalDate today = LocalDate.of(2026, 12, 17);
    private final RuleSimulateParam input = new RuleSimulateParam();
    private final RuleRow rule = new RuleRow();
    private final WareBin first = bin("A");
    private final WareBin second = bin("B");
    private final Sku sku = new Sku();
    private final Pack pack = new Pack();

    @BeforeEach
    void setUp() {
        input.setWarehouseId("wh");
        input.setEntrusterId("client");
        input.setShipperId("owner");
        input.setSkuId("sku");
        input.setQty(BigDecimal.valueOf(100));
        input.setBonded(false);
        input.setQcStatus(QcStatusEnum.NORMAL);
        rule.setWarehouseId("wh");
        rule.setRulePriority(100);
        rule.setRuleName("通用");
        sku.setQtyUnit("011");
        pack.setOuterQty(BigDecimal.valueOf(24));
    }

    private WareBin bin(String id) {
        var bin = new WareBin();
        bin.setWarehouseId("wh");
        bin.setWareZoneId(id);
        bin.setWareBinId(id);
        bin.setWareBinCode(id);
        bin.setMaxQty(BigDecimal.valueOf(100));
        bin.setQtyUnit("011");
        bin.setEnabled(true);
        return bin;
    }

    private WareZone zone(String id) {
        var zone = new WareZone();
        zone.setWarehouseId("wh");
        zone.setWareZoneId(id);
        zone.setWareZoneType(WareZoneTypeEnum.STORAGE);
        zone.setWareZoneMode(WareZoneModeEnum.GENERAL);
        zone.setEnabled(true);
        return zone;
    }

    private Scenario scenario(RuleStepParam... items) {
        rule.setItems(List.of(items));
        return new Scenario(rule, input, sku, pack, Map.of("A", first, "B", second),
                Map.of("A", zone("A"), "B", zone("B")), Map.of("011", unit("011", 0),
                        "033", unit("033", 6), "035", unit("035", 6)), today);
    }

    private Unit unit(String code, int precision) {
        var unit = new Unit();
        unit.setUnitId(code);
        unit.setUnitCode(code);
        unit.setDecimalPlaces(precision);
        return unit;
    }

    private RuleStepParam step(String code, int order, Map<String, Object> params) {
        var step = new RuleStepParam();
        step.setRuleCode(RuleCodeEnum.valueOf(code));
        step.setEnabled(true);
        step.setRuleOrder(order);
        step.setRuleParams(params);
        return step;
    }

    @Test
    void matchOneRuleByPriorityAndDetectWildcards() {
        var customer = new RuleRow();
        customer.setWarehouseId("wh");
        customer.setEntrusterId("client");
        customer.setRulePriority(20);
        var product = new RuleRow();
        product.setWarehouseId("wh");
        product.setEntrusterId("client");
        product.setSkuId("sku");
        product.setRulePriority(10);
        var all = List.of(rule, customer, product);
        assertThat(RuleMatch.select(all, "wh", "client", "sku", null)).containsSame(product);
        assertThat(RuleMatch.select(all, "wh", "client", "other", null)).containsSame(customer);
        assertThat(RuleMatch.select(all, "wh", "other", "sku", null)).containsSame(rule);
        assertThat(RuleMatch.select(all, "other", "other", "sku", null)).isEmpty();
        product.setRulePriority(20);
        assertThat(RuleMatch.overlaps(customer, product)).isTrue();
        assertThatThrownBy(() -> RuleMatch.select(all, "wh", "client", "sku", null)).isInstanceOf(BusinessException.class);
        product.setEntrusterId("other");
        assertThat(RuleMatch.overlaps(customer, product)).isFalse();
    }

    @Test
    void limitVersusPreferenceAndPlanCapacity() {
        var planned = new BinOccupancy();
        planned.setWareBinId("A");
        planned.setPlanned(true);
        planned.setShipperId("other");
        planned.setQty(BigDecimal.valueOf(40));
        input.setOccupancies(List.of(planned));
        var step = step("ZONE", 10, Map.of("mode", "ONLY", "wareZoneIds", List.of("A")));
        var put = new PutRuleEngine();
        assertThat(put.compute(scenario(step)).getRemaining()).isEqualByComparingTo("40");
        step.setRuleParams(Map.of("mode", "PREFER", "wareZoneIds", List.of("A")));
        assertThat(put.compute(scenario(step)).getAllocations()).extracting(Allocation::getQty)
                .usingElementComparator(BigDecimal::compareTo).containsExactly(BigDecimal.valueOf(60), BigDecimal.valueOf(40));
        var mixing = step("MIXING", 20, Map.of("attributes", List.of("SHIPPER")));
        assertThat(put.compute(scenario(step, mixing)).getAllocations()).extracting(Allocation::getBin).containsExactly("B");
        input.setPalletNo("P1");
        assertThat(put.compute(scenario(step)).getAllocations()).extracting(Allocation::getBin).containsExactly("B");
        second.setMaxQty(BigDecimal.ZERO);
        assertThat(put.compute(scenario(step)).getRemaining()).isEqualByComparingTo("100");
    }

    @Test
    void weightVolumeAndMissingData() {
        first.setMaxVolume(BigDecimal.TEN);
        first.setVolumeUnit("033");
        first.setMaxWeight(BigDecimal.valueOf(25));
        first.setWeightUnit("035");
        sku.setWeightUnit("035");
        sku.setVolumeUnit("033");
        second.setEnabled(false);
        var put = new PutRuleEngine();
        assertThat(put.compute(scenario()).getAssigned()).isZero();
        input.setGross(BigDecimal.valueOf(100));
        input.setVolume(BigDecimal.valueOf(20));
        assertThat(put.compute(scenario()).getAssigned()).isEqualByComparingTo("25");
        input.setBonded(true);
        assertThat(put.compute(scenario()).getAssigned()).isZero();
    }

    private StockSample stock(String id) {
        var row = new StockSample();
        row.setSource(id);
        row.setWareBinId("A");
        row.setEntrusterId(input.getEntrusterId());
        row.setShipperId(input.getShipperId());
        row.setSkuId(input.getSkuId());
        row.setStockStage(StockStageEnum.STORED);
        row.setQcStatus(QcStatusEnum.NORMAL);
        row.setBonded(false);
        row.setQty(BigDecimal.valueOf(100));
        row.setUsedQty(BigDecimal.valueOf(20));
        row.setFrozenQty(BigDecimal.TEN);
        row.setReceiveTime(today.atStartOfDay());
        return row;
    }

    @Test
    void cartonEvidenceAndAvailableQty() {
        var row = stock("one");
        input.setStocks(List.of(row));
        var carton = step("CARTON", 20, Map.of());
        var pick = new PickRuleEngine();
        assertThat(pick.compute(scenario(carton)).getAssigned()).isEqualByComparingTo("70");
        input.setQty(BigDecimal.valueOf(55));
        assertThat(pick.compute(scenario(carton)).getAllocations()).extracting(Allocation::getMode).containsExactly("LOOSE");
        row.setCartons(2);
        var result = pick.compute(scenario(carton));
        assertThat(result.getAllocations()).extracting(Allocation::getQty).containsExactly(BigDecimal.valueOf(48), BigDecimal.valueOf(7));
        row.setCartons(3);
        assertThatThrownBy(() -> pick.compute(scenario(carton))).isInstanceOf(BusinessException.class);
    }

    @Test
    void orderedPreferencesAndIndependentSources() {
        var a = stock("loose");
        a.setExpiryDays(1);
        a.setExpiryType(ExpiryTypeEnum.RECEIPT);
        var b = stock("sealed");
        b.setExpiryDate(today.plusDays(3));
        b.setCartons(2);
        var c = stock("bad");
        c.setExpiryDate(today.minusDays(1));
        input.setStocks(List.of(b, a, c, stock("missing")));
        var expiry = step("EXPIRY", 10, Map.of());
        expiry.setMissingExpiryPolicy(MissingExpiryPolicyEnum.REJECT);
        var carton = step("CARTON", 20, Map.of());
        var pick = new PickRuleEngine();
        var result = pick.compute(scenario(carton, expiry));
        assertThat(result.getAllocations().getFirst().getKey()).isEqualTo("loose");
        assertThat(result.getCandidates()).extracting(Candidate::getReason).containsExactly("EXPIRED", "MISSING", "ELIGIBLE", "ELIGIBLE");
        carton.setRuleOrder(5);
        assertThat(pick.compute(scenario(expiry, carton)).getAllocations().getFirst().getKey()).isEqualTo("sealed");
        a.setShipperId("other");
        b.setStockStage(StockStageEnum.REVIEW);
        assertThat(pick.compute(scenario(carton, expiry)).getAssigned()).isZero();
        expiry.setMissingExpiryPolicy(MissingExpiryPolicyEnum.LAST);
        assertThat(pick.compute(scenario(carton, expiry)).getAssigned()).isEqualByComparingTo("70");
    }

    private OrderSample order(int number, String carrier, boolean bonded, String platform) {
        var order = new OrderSample();
        order.setOrderNo(String.valueOf(number));
        order.setEntrusterId("client");
        order.setCarrierId(carrier);
        order.setBonded(bonded);
        order.setAudited(true);
        order.setGrouped(false);
        order.setCreated(today.atTime(23, 0).plusSeconds(number));
        order.setPlatform(platform);
        return order;
    }

    @Test
    void waveWindowGroupThenSplitWithFixedBoundaries() {
        var wave = new WaveRuleEngine();
        var orders = new ArrayList<OrderSample>();
        for (int i = 0; i < 150; i++) {
            orders.add(order(i, "SF", false, "shop"));
        }
        orders.add(order(150, "SF", true, "shop"));
        orders.add(order(151, "SF", false, "mall"));
        orders.add(order(152, "ZT", false, "shop"));
        orders.add(order(153, "SF", false, "shop"));
        orders.getLast().setGrouped(true);
        orders.add(order(154, "SF", false, "shop"));
        orders.getLast().setCreated(today.atTime(7, 0));
        input.setOrders(orders);
        rule.setMaxOrderCount(100);
        rule.setItems(List.of(step("WINDOW", 10, Map.of("start", "23:00", "end", "07:00")),
                step("PLATFORM", 20, Map.of("values", List.of(), "group", true)),
                step("CREATED", 30, Map.of("direction", "DESCENDING"))));
        var now = today.atStartOfDay(ZoneId.of("Asia/Shanghai"));
        var result = wave.compute(List.of(rule), input, now, matched -> new WaveRuleCatalog().validate(matched.getItems(), true));
        assertThat(result.getWaves()).extracting(group -> group.getOrders().size()).containsExactly(100, 50, 1, 1, 1);
        assertThat(result.getWaves().getFirst().getOrders().getFirst()).isEqualTo("149");
        assertThat(result.getRemaining()).isEqualByComparingTo("2");
        assertThat(result.getSnapshots()).hasSize(1);
        orders.add(orders.getFirst());
        assertThatThrownBy(() -> wave.compute(List.of(rule), input, now, r -> { })).isInstanceOf(BusinessException.class);
    }

    @Test
    void scheduleUsesWarehouseLocalTimeAndDoesNotRun() {
        var now = today.atStartOfDay(ZoneId.of("Asia/Shanghai"));
        assertThat(RuleSchedule.preview("0 0 9,11 * * *", now)).hasSize(5)
                .startsWith("2026-12-17T09:00+08:00", "2026-12-17T11:00+08:00");
        assertThat(RuleSchedule.preview(null, now)).isEmpty();
        assertThatThrownBy(() -> RuleSchedule.preview("invalid", now)).isInstanceOf(BusinessException.class);
    }

    @Test
    void catalogRejectsUnknownParametersDuplicatesAndInvalidCombinations() {
        var put = new PutRuleCatalog();
        var pick = new PickRuleCatalog();
        assertThat(put.definitions()).hasSize(13);
        assertThat(pick.definitions()).hasSize(12);
        assertThat(new WaveRuleCatalog().definitions()).hasSize(9);
        var empty = step("EMPTY", 10, Map.of());
        var vacant = step("VACANT", 20, Map.of());
        assertThatThrownBy(() -> put.validate(List.of(empty, vacant), true)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> put.validate(List.of(empty, empty), true)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> pick.validate(List.of(empty), true)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> put.validate(List.of(step("EMPTY", 20, Map.of("custom", "invalid"))), true))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> pick.validate(List.of(step("EXACT", 10, Map.of())), true)).isInstanceOf(BusinessException.class);
        vacant.setEnabled(false);
        put.validate(List.of(empty, vacant), true);
    }
}
