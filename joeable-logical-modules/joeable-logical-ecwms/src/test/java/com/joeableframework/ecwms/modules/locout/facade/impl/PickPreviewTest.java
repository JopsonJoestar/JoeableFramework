package com.joeableframework.ecwms.modules.locout.facade.impl;

import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import com.joeableframework.ecwms.common.enums.StockStageEnum;
import com.joeableframework.ecwms.common.enums.WareZoneModeEnum;
import com.joeableframework.ecwms.common.enums.WareZoneTypeEnum;
import com.joeableframework.ecwms.modules.basedata.catalog.SkuCatalog;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.SkuPackSnapshot;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareBin;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareZone;
import com.joeableframework.ecwms.modules.basedata.service.IWareBinService;
import com.joeableframework.ecwms.modules.basedata.service.IWareZoneService;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJob;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobTaskItem;
import com.joeableframework.ecwms.modules.locout.facade.support.LocoutPickPlanner;
import com.joeableframework.ecwms.modules.rule.convert.PickRuleConvert;
import com.joeableframework.ecwms.modules.rule.convert.PickRuleItemConvert;
import com.joeableframework.ecwms.modules.rule.domain.entity.PickRule;
import com.joeableframework.ecwms.modules.rule.engine.pick.PickRuleEngine;
import com.joeableframework.ecwms.modules.rule.service.IPickRuleItemService;
import com.joeableframework.ecwms.modules.rule.service.IPickRuleService;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockOrigin;
import com.joeableframework.ecwms.modules.stock.ledger.StockLedger;
import com.joeableframework.ecwms.modules.stock.service.IStockItemService;
import com.joeableframework.ecwms.modules.stock.service.IStockOriginService;
import com.joeableframework.security.principal.LoginUserDetails;
import com.joeableframework.security.util.SecurityUtil;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

class PickPreviewTest {

    private final IPickRuleService ruleHeaderOperations = mock(IPickRuleService.class);
    private final IWareBinService binService = mock(IWareBinService.class);
    private final IWareZoneService zoneService = mock(IWareZoneService.class);
    private final IStockItemService stockService = mock(IStockItemService.class);
    private final IStockOriginService originService = mock(IStockOriginService.class);
    private final SkuCatalog skuCatalog = mock(SkuCatalog.class);
    private final JsonMapper mapper = JsonMapper.builder().build();
    private final LocoutPickPlanner planning = new LocoutPickPlanner(ruleHeaderOperations, mock(IPickRuleItemService.class),
            Mappers.getMapper(PickRuleConvert.class), Mappers.getMapper(PickRuleItemConvert.class),
            new PickRuleEngine(), mapper, stockService, originService, zoneService, binService, skuCatalog,
            new StockLedger(null, null, null, null, mapper));
    private final LocalDate today = LocalDate.of(2026, 12, 18);

    @Test
    void projectedStockCompetesInSelectionOrderWithoutWritingThePreview() {
        var task = task();
        var job = new LocoutJob();
        job.setWarehouseId("wh");
        job.setEntrusterId("owner");
        job.setBonded(false);
        var stock = stock();
        var rule = new PickRule();
        rule.setRuleId("rule");
        rule.setWarehouseId("wh");
        rule.setRulePriority(1);
        when(ruleHeaderOperations.listEnabled("wh")).thenReturn(List.of(rule));
        var user = LoginUserDetails.forSession("user", "tester", "计划员", "identity", "org", "001004", "本部门",
                Set.of(), "role", "002", "库管", Set.of("Ecwms:Locout:JobTask:PlanPreview"), "2");
        try (var security = mockStatic(SecurityUtil.class)) {
            security.when(SecurityUtil::requireLoginUser).thenReturn(user);
            var prior = Map.of("stock", new LocoutPickPlanner.Projection(new BigDecimal("60"), 1));
            var shortLine = planning.compute(job, task, new BigDecimal("50"), today, prior, null, false).getResult();
            assertThat(shortLine.getSuccess()).isFalse();
            assertThat(shortLine.getRemaining()).isEqualByComparingTo("10");
            assertThat(shortLine.getSources()).isEmpty();
            assertThat(stock.getUsedQty()).isZero();
            var ready = planning.compute(job, task, task.getTaskQty(), today, prior, null, false).getResult();
            assertThat(ready.getSuccess()).isTrue();
            assertThat(ready.getSources().getFirst().getQty()).isEqualByComparingTo("40");
            stock.setUsedQty(new BigDecimal("60.000000"));
            stock.setVersion(2L);
            var confirmation = planning.compute(job, task, task.getTaskQty(), today, Map.of(), null, false).getResult();
            assertThat(confirmation.getFingerprint()).isEqualTo(ready.getFingerprint());
            stock.setVersion(3L);
            var stale = planning.compute(job, task, task.getTaskQty(), today, Map.of(), null, false).getResult();
            assertThat(stale.getFingerprint()).isNotEqualTo(ready.getFingerprint());
            when(ruleHeaderOperations.listEnabled("wh")).thenReturn(List.of());
            var manual = planning.compute(job, task, task.getTaskQty(), today, Map.of(), null, false).getResult();
            assertThat(manual.getManual()).isTrue();
            assertThat(manual.getSuccess()).isFalse();
            assertThat(manual.getSources().getFirst().getAvailableQty()).isEqualByComparingTo("40");
            task.setBatchNo("wrong");
            assertThat(planning.compute(job, task, task.getTaskQty(), today, Map.of(), null, false).getResult().getSources()).isEmpty();
        }
    }

    private LocoutJobTaskItem task() {
        var task = new LocoutJobTaskItem();
        task.setVersion(1L);
        task.setLocoutJobTaskItemId("task");
        task.setSkuId("sku");
        task.setEntrusterId("owner");
        task.setShipperId("shipper");
        task.setPackId("pack");
        task.setPackSnapshot("{}");
        task.setQcStatus(QcStatusEnum.NORMAL);
        task.setQtyUnit("001");
        task.setTaskQty(new BigDecimal("40"));
        when(skuCatalog.readPack("{}")).thenReturn(new SkuPackSnapshot());
        return task;
    }

    private StockItem stock() {
        var bin = new WareBin();
        bin.setWarehouseId("wh");
        bin.setWareBinId("bin");
        bin.setWareBinCode("A01");
        bin.setWareZoneId("zone");
        bin.setEnabled(true);
        var zone = new WareZone();
        zone.setWarehouseId("wh");
        zone.setWareZoneId("zone");
        zone.setWareZoneType(WareZoneTypeEnum.STORAGE);
        zone.setWareZoneMode(WareZoneModeEnum.GENERAL);
        zone.setEnabled(true);
        when(binService.listByIds(any())).thenReturn(List.of(bin));
        when(zoneService.listByIds(any())).thenReturn(List.of(zone));
        var row = new StockItem();
        row.setStockOriginId("origin");
        row.setStockItemId("stock");
        row.setVersion(1L);
        row.setSysOrgCode("001004");
        row.setWareBinId("bin");
        row.setEntrusterId("owner");
        row.setShipperId("shipper");
        row.setSkuId("sku");
        row.setStockQty(new BigDecimal("100"));
        row.setUsedQty(BigDecimal.ZERO);
        row.setFrozenQty(BigDecimal.ZERO);
        row.setStockStage(StockStageEnum.STORED);
        row.setQcStatus(QcStatusEnum.NORMAL);
        var source = new StockOrigin();
        source.setStockOriginId("origin");
        source.setWarehouseId("wh");
        source.setEntrusterId("owner");
        source.setShipperId("shipper");
        source.setSkuId("sku");
        source.setPackId("pack");
        source.setReceiveTime(today.atStartOfDay());
        source.setBonded(false);
        when(stockService.list(any())).thenReturn(List.of(row));
        when(originService.listByIds(any())).thenReturn(List.of(source));
        return row;
    }
}
