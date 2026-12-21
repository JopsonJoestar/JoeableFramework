package com.joeableframework.ecwms.modules.locner.facade.impl;

import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocnerFrozenStatusEnum;
import com.joeableframework.ecwms.common.enums.LocnerFrozenTypeEnum;
import com.joeableframework.ecwms.common.enums.LocnerMoveStatusEnum;
import com.joeableframework.ecwms.common.enums.LocnerMoveTypeEnum;
import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import com.joeableframework.ecwms.common.enums.WareZoneTypeEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.directory.AuditNameResolver;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Unit;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.FrozenCreateParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.FrozenReleaseParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.MoveCancelParam;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerFrozen;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerFrozenItem;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerMove;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerMoveItem;
import com.joeableframework.ecwms.modules.locner.facade.support.LocnerFrozenPosting;
import com.joeableframework.ecwms.modules.locner.facade.support.LocnerMovePosting;
import com.joeableframework.ecwms.modules.locner.facade.support.LocnerStockSource;
import com.joeableframework.ecwms.modules.locner.guard.LocnerCountGuard;
import com.joeableframework.ecwms.modules.locner.service.ILocnerFrozenItemService;
import com.joeableframework.ecwms.modules.locner.service.ILocnerFrozenService;
import com.joeableframework.ecwms.modules.locner.service.ILocnerMoveItemService;
import com.joeableframework.ecwms.modules.locner.service.ILocnerMoveService;
import com.joeableframework.ecwms.modules.stock.capacity.StockCapacity;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockEvent;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.ecwms.modules.stock.ledger.StockLedger;
import com.joeableframework.ecwms.modules.stock.measure.StockMeasure;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LocnerMoveFrozenTest {

    @Mock private StockLedger ledger;
    @Mock private DataAccessScope access;
    @Mock private AuditNameResolver auditNames;
    @Mock private LocnerCountGuard guard;
    @Mock private LocnerStockSource stocks;
    @Mock private StockCapacity capacity;
    @Mock private LocnerMovePosting locnerMovePosting;
    @Mock private ILocnerMoveService moves;
    @Mock private ILocnerMoveItemService moveItems;
    @Mock private ILocnerFrozenService freezes;
    @Mock private ILocnerFrozenItemService frozenItems;

    @InjectMocks private LocnerMoveFacade moveFacade;
    @InjectMocks private LocnerFrozenFacade frozenFacade;
    @InjectMocks private LocnerFrozenPosting locnerFrozenPosting;

    @Test
    void freeQuantityAndPrecisionAreCheckedBeforePosting() {
        var stock = new StockItem();
        stock.setStockQty(new BigDecimal("100"));
        stock.setUsedQty(new BigDecimal("20"));
        stock.setFrozenQty(BigDecimal.TEN);
        var free = LocnerStockSource.free(stock);
        assertThat(free).isEqualByComparingTo("70");
        LocnerStockSource.checkAmount(new BigDecimal("70.000000"), free, 0);
        for (String value : List.of("70.000001", "0.01", "0", "-1")) {
            assertThatThrownBy(() -> LocnerStockSource.checkAmount(new BigDecimal(value), free, 0))
                    .isInstanceOf(BusinessException.class);
        }
    }

    @Test
    void quarantineReplenishmentAndQualityHaveIndependentRestrictions() {
        LocnerMovePosting.checkZone(LocnerMoveTypeEnum.QUARANTINE, QcStatusEnum.NORMAL, WareZoneTypeEnum.STORAGE, WareZoneTypeEnum.QUARANTINE);
        LocnerMovePosting.checkZone(LocnerMoveTypeEnum.RELEASE, QcStatusEnum.NORMAL, WareZoneTypeEnum.QUARANTINE, WareZoneTypeEnum.STORAGE);
        LocnerMovePosting.checkZone(LocnerMoveTypeEnum.RELEASE, QcStatusEnum.DEFECTIVE, WareZoneTypeEnum.QUARANTINE, WareZoneTypeEnum.DEFECTIVE);
        assertThatThrownBy(() -> LocnerMovePosting.checkZone(LocnerMoveTypeEnum.REPLENISHMENT, QcStatusEnum.NORMAL,
                WareZoneTypeEnum.STORAGE, WareZoneTypeEnum.STORAGE)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> LocnerMovePosting.checkZone(LocnerMoveTypeEnum.MANUAL, QcStatusEnum.DEFECTIVE,
                WareZoneTypeEnum.QUARANTINE, WareZoneTypeEnum.PICKING)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> LocnerMovePosting.checkZone(LocnerMoveTypeEnum.RELEASE, QcStatusEnum.NORMAL,
                WareZoneTypeEnum.STORAGE, WareZoneTypeEnum.PICKING)).isInstanceOf(BusinessException.class);
    }

    @Test
    void partialMovesConsumePlanCapacityAndLastMoveCarriesTheRemainder() {
        var line = new LocnerMoveItem();
        line.setPlanQty(new BigDecimal("3"));
        line.setPlanPiece(BigDecimal.ONE);
        line.setPlanArea(BigDecimal.ONE);
        line.setPlanGrossWeight(BigDecimal.TEN);
        line.setMoveQty(BigDecimal.ZERO);
        LocnerMovePosting.advance(line, StockMeasure.outstanding(line).take(BigDecimal.ONE));
        assertThat(line.getLocnerMoveStatus()).isEqualTo(LocnerMoveStatusEnum.MOVING);
        assertThat(StockMeasure.outstanding(line).getQty()).isEqualByComparingTo("2");
        assertThat(StockMeasure.outstanding(line).getPiece()).isEqualByComparingTo("0.666667");
        LocnerMovePosting.advance(line, StockMeasure.outstanding(line));
        assertThat(line.getLocnerMoveStatus()).isEqualTo(LocnerMoveStatusEnum.COMPLETED);
        assertThat(line.getMoveArea()).isEqualByComparingTo("1");
        assertThat(line.getMoveGrossWeight()).isEqualByComparingTo("10");
        assertThat(line.getMoveVolume()).isNull();
        assertThat(StockMeasure.outstanding(line).getPiece()).isZero();
    }

    @Test
    void cancelOnlyUnlocksPendingLinesAndRetryDoesNotUnlockAgain() {
        var header = new LocnerMove();
        header.setWarehouseId("wh");
        header.setLocnerMoveId("mv");
        header.setLocnerMoveNo("MV-1");
        header.setVersion(2L);
        header.setSysOrgCode("org");
        header.setLocnerMoveStatus(LocnerMoveStatusEnum.MOVING);
        var done = new LocnerMoveItem();
        done.setLocnerMoveStatus(LocnerMoveStatusEnum.COMPLETED);
        var partial = new LocnerMoveItem();
        partial.setLocnerMoveItemId("line");
        partial.setStockItemId("stock");
        partial.setTargetWareBinId("bin");
        partial.setLocnerMoveStatus(LocnerMoveStatusEnum.MOVING);
        partial.setPlanQty(new BigDecimal("60"));
        partial.setMoveQty(new BigDecimal("20"));
        var param = new MoveCancelParam();
        param.setWarehouseId("wh");
        param.setLocnerMoveId("mv");
        param.setVersion(2L);
        param.setEventKey("retry");
        param.setReason("不再补货");
        var stock = new StockItem();
        var event = new StockEvent();
        when(moves.getOptById("mv")).thenReturn(Optional.of(header));
        param.setVersion(1L);
        assertThatThrownBy(() -> moveFacade.doCancel(param)).isInstanceOf(BusinessException.class);
        param.setVersion(2L);
        when(moveItems.listByMoveId("mv")).thenReturn(List.of(done, partial));
        when(stocks.load("wh", List.of("stock"), true)).thenReturn(Map.of("stock", stock));
        when(ledger.find("UNLOCK/mv/retry", param)).thenReturn(null, event);
        when(ledger.begin("UNLOCK/mv/retry", param, "wh", "org", "w_locner_move", "mv", "MV-1")).thenReturn(event);
        when(moveItems.updateById(partial)).thenReturn(true);
        when(moves.updateById(header)).thenReturn(true);
        moveFacade.doCancel(param);
        moveFacade.doCancel(param);
        verify(ledger).unlock(event, 1, stock, "line");
        verify(guard).checkWrite("wh", "bin");
        verify(moveItems).updateById(partial);
        verify(moveItems).listByMoveId("mv");
        verifyNoMoreInteractions(moveItems);
        assertThat(partial.getCancelQty()).isEqualByComparingTo("40");
        assertThat(partial.getMoveQty()).isEqualByComparingTo("20");
        assertThat(header.getLocnerMoveStatus()).isEqualTo(LocnerMoveStatusEnum.COMPLETED);
        assertThat(header.getCancelReason()).isEqualTo(param.getReason());
    }

    @Test
    void manualFreezeAndReleaseCannotImpersonateCountOperations() {
        var creation = new FrozenCreateParam();
        creation.setLocnerFrozenType(LocnerFrozenTypeEnum.COUNT);
        assertThatThrownBy(() -> frozenFacade.doFreeze(creation)).isInstanceOf(BusinessException.class);
        var header = new LocnerFrozen();
        header.setLocnerFrozenId("cf");
        header.setWarehouseId("wh");
        header.setVersion(0L);
        header.setLocnerFrozenType(LocnerFrozenTypeEnum.COUNT);
        header.setLocnerFrozenStatus(LocnerFrozenStatusEnum.FROZEN);
        when(freezes.getOptById("cf")).thenReturn(Optional.of(header));
        var release = new FrozenReleaseParam();
        release.setLocnerFrozenId("cf");
        release.setWarehouseId("wh");
        release.setVersion(0L);
        assertThatThrownBy(() -> frozenFacade.doUnfreeze(release)).isInstanceOf(BusinessException.class)
                .hasMessageContaining("不能手工解冻");
    }

    @Test
    void onlyTheRemainingShareOfThisFreezeCanBeReleased() {
        var header = new LocnerFrozen();
        header.setLocnerFrozenId("fr");
        header.setLocnerFrozenNo("FR-1");
        header.setWarehouseId("wh");
        header.setSysOrgCode("org");
        var row = new LocnerFrozenItem();
        row.setLocnerFrozenItemId("line");
        row.setStockItemId("item");
        row.setWareBinId("bin");
        row.setFrozenQty(BigDecimal.TEN);
        row.setUnfrozenQty(BigDecimal.ZERO);
        var stock = new StockItem();
        stock.setWarehouseId("wh");
        stock.setWareBinId("bin");
        stock.setQtyUnit("001");
        stock.setFrozenQty(new BigDecimal("50"));
        var unit = new Unit();
        unit.setDecimalPlaces(0);
        var space = new StockCapacity.Space(Map.of(), Map.of(), Map.of("001", unit), List.of());
        when(capacity.load("wh", Set.of("bin"), false)).thenReturn(space);
        when(freezes.updateById(header)).thenReturn(true);
        when(frozenItems.updateById(row)).thenReturn(true);
        var event = new StockEvent();
        when(ledger.begin("release", "request", "wh", "org", "w_locner_frozen", "fr", "FR-1")).thenReturn(event);
        var rows = List.of(row);
        var balances = Map.of("item", stock);
        locnerFrozenPosting.release(header, rows, balances, Map.of("line", BigDecimal.ONE), "初次放行", "release", "request");
        assertThat(header.getLocnerFrozenStatus()).isEqualTo(LocnerFrozenStatusEnum.RELEASING);
        assertThat(LocnerFrozenPosting.remaining(row)).isEqualByComparingTo("9");
        assertThatThrownBy(() -> locnerFrozenPosting.release(header, rows, balances, Map.of("line", BigDecimal.TEN),
                "超额", "invalid", "request")).isInstanceOf(BusinessException.class);
        locnerFrozenPosting.release(header, rows, balances, Map.of("line", new BigDecimal("9")), "全部放行", "release", "request");
        verify(ledger).freeze(event, 1, stock, new BigDecimal("-1"), "line");
        verify(ledger).freeze(event, 1, stock, new BigDecimal("-9"), "line");
        assertThat(header.getLocnerFrozenStatus()).isEqualTo(LocnerFrozenStatusEnum.RELEASED);
        assertThat(LocnerFrozenPosting.remaining(row)).isZero();
    }
}
