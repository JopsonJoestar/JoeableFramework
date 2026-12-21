package com.joeableframework.ecwms.modules.locout.facade.impl;

import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocoutStatusEnum;
import com.joeableframework.ecwms.common.enums.StockStageEnum;
import com.joeableframework.ecwms.common.enums.WareZoneModeEnum;
import com.joeableframework.ecwms.common.enums.WareZoneTypeEnum;
import com.joeableframework.ecwms.common.enums.WaveStatusEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Unit;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareBin;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareZone;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.locout.convert.ExecutionConvert;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ExecutionLineParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.PickConfirmParam;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJob;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobPickItem;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobWave;
import com.joeableframework.ecwms.modules.locout.facade.support.LocoutJobGuard;
import com.joeableframework.ecwms.modules.locout.facade.support.LocoutJobProgress;
import com.joeableframework.ecwms.modules.locout.facade.support.LocoutStockSource;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobPickItemService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobWaveService;
import com.joeableframework.ecwms.modules.stock.capacity.StockCapacity;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockEvent;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockOrigin;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockUsed;
import com.joeableframework.ecwms.modules.stock.ledger.StockLedger;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class LocoutPickingTest {
    private final LocoutJobGuard jobGuard = mock(LocoutJobGuard.class);
    private final LocoutStockSource stockSource = mock(LocoutStockSource.class);
    private final ILocoutJobPickItemService picks = mock(ILocoutJobPickItemService.class);
    private final ILocoutJobWaveService waves = mock(ILocoutJobWaveService.class);
    private final StockLedger ledger = mock(StockLedger.class);
    private final StockCapacity capacity = mock(StockCapacity.class);
    private final LocoutJobProgress progress = mock(LocoutJobProgress.class);
    private final LocoutPickFacade facade = new LocoutPickFacade(jobGuard, stockSource, Mappers.getMapper(ExecutionConvert.class),
            mock(DataAccessScope.class), picks, waves, ledger, capacity, progress);

    @Test
    void retryDoesNotRepeatTransferOrAdvanceProgress() {
        var request = request();
        when(ledger.find("PICK/W/once", request)).thenReturn(new StockEvent());
        facade.doConfirm(request);
        verifyNoInteractions(picks, waves, progress, capacity);
    }

    @Test
    void pickUsesWaveOrderAndLeavesAnIndependentRemainderForShortage() {
        var request = request();
        var first = line(1, 10);
        var second = line(2, 20);
        when(picks.listByIds(any())).thenReturn(List.of(second, first));
        when(picks.save(any())).thenReturn(true);
        when(picks.updateById(any(LocoutJobPickItem.class))).thenReturn(true);
        var event = new StockEvent();
        event.setStockEventId("event");
        when(ledger.begin("PICK/W/once", request, "W", "org", "w_locout_job_wave", "wave", "WV"))
                .thenReturn(event);
        when(ledger.pick(eq(event), anyInt(), any(), any(), any(), any())).thenReturn(new StockUsed());
        facade.doConfirm(request);

        var pending = ArgumentCaptor.forClass(LocoutJobPickItem.class);
        verify(picks).save(pending.capture());
        assertThat(first.getPickQty()).isEqualByComparingTo("10");
        assertThat(second.getPickQty()).isEqualByComparingTo("2");
        assertThat(second.getPlanQty()).isEqualByComparingTo("2");
        assertThat(pending.getValue().getParentPickItemId()).isEqualTo("p2");
        assertThat(pending.getValue().getPlanQty()).isEqualByComparingTo("18");
        assertThat(pending.getValue().getStockEventId()).isNull();
        assertThat(pending.getValue().getLocoutStatus()).isEqualTo(LocoutStatusEnum.ALLOCATED);
        assertThat(pending.getValue().getSourceStockUsedId()).isEqualTo("u2");
        verify(progress).refresh("j1");
        verify(progress).refresh("j2");
    }

    @Test
    void rejectedIfAnyMemberHasChangedSincePreview() {
        var request = request();
        var stale = line(2, 20);
        stale.setVersion(1L);
        var first = line(1, 10);
        when(picks.listByIds(any())).thenReturn(List.of(first, stale));
        assertThatThrownBy(() -> facade.doConfirm(request)).isInstanceOf(BusinessException.class);
        verifyNoInteractions(progress);
    }

    private PickConfirmParam request() {
        var warehouse = new Warehouse();
        warehouse.setWarehouseId("W");
        warehouse.setTimeZone("Asia/Shanghai");
        when(jobGuard.lock("W")).thenReturn(warehouse);
        var wave = new LocoutJobWave();
        wave.setLocoutJobWaveId("wave");
        wave.setLocoutJobWaveNo("WV");
        wave.setWarehouseId("W");
        wave.setSysOrgCode("org");
        wave.setWaveStatus(WaveStatusEnum.AUDITED);
        when(waves.getOptById("wave")).thenReturn(Optional.of(wave));
        var unit = new Unit();
        unit.setDecimalPlaces(0);
        var zones = Map.of("A", zone("A", WareZoneTypeEnum.STORAGE), "R", zone("R", WareZoneTypeEnum.REVIEW));
        when(capacity.load("W", Set.of("A", "R"), false)).thenReturn(
                new StockCapacity.Space(Map.of(), zones, Map.of("011", unit), List.of()));
        var request = new PickConfirmParam();
        request.setSourceBin("A");
        request.setTargetBin("R");
        request.setWarehouseId("W");
        request.setLocoutJobWaveId("wave");
        request.setBarcode("SKU");
        request.setQty(BigDecimal.valueOf(12));
        request.setEventKey("once");
        request.setItems(List.of("p2", "p1").stream().map(id -> {
            var choice = new ExecutionLineParam();
            choice.setId(id);
            choice.setVersion(0L);
            return choice;
        }).toList());
        return request;
    }

    private WareZone zone(String id, WareZoneTypeEnum type) {
        var bin = new WareBin();
        bin.setWareBinId(id);
        bin.setWareZoneId(id);
        bin.setWareBinCode(id);
        when(jobGuard.scanBin("W", id)).thenReturn(bin);
        var zone = new WareZone();
        zone.setEnabled(true);
        zone.setWareZoneMode(WareZoneModeEnum.GENERAL);
        zone.setWareZoneType(type);
        return zone;
    }

    private LocoutJobPickItem line(int number, int qty) {
        var job = new LocoutJob();
        job.setWarehouseId("W");
        job.setSysOrgCode("org");
        job.setWaveOrder(number);
        job.setLocoutJobWaveId("wave");
        job.setLocoutJobId("j" + number);
        job.setBonded(false);
        when(jobGuard.job("W", job.getLocoutJobId())).thenReturn(job);
        var pick = new LocoutJobPickItem();
        pick.setVersion(0L);
        pick.setLocoutJobPickItemId("p" + number);
        pick.setLocoutJobId(job.getLocoutJobId());
        pick.setLocoutJobTaskItemId("t" + number);
        pick.setLocoutStatus(LocoutStatusEnum.ALLOCATED);
        pick.setPlanQty(BigDecimal.valueOf(qty));
        pick.setPickQty(BigDecimal.ZERO);
        pick.setStockItemId("s" + number);
        pick.setSourceStockUsedId("u" + number);
        var stock = new StockItem();
        stock.setStockQty(pick.getPlanQty());
        stock.setQtyUnit("011");
        stock.setWareBinId("A");
        when(stockSource.held(job, "t" + number, "s" + number, "u" + number, StockStageEnum.STORED,
                pick.getPlanQty())).thenReturn(stock);
        var origin = new StockOrigin();
        origin.setBonded(false);
        when(stockSource.origin(stock)).thenReturn(origin);
        return pick;
    }
}
