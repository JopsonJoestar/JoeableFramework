package com.joeableframework.ecwms.modules.locin.facade.impl;

import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocinStatusEnum;
import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import com.joeableframework.ecwms.common.enums.StockChangeEnum;
import com.joeableframework.ecwms.common.enums.WareZoneModeEnum;
import com.joeableframework.ecwms.common.enums.WareZoneTypeEnum;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Unit;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareBin;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareZone;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.PutawayParam;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJob;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobPlanItem;
import com.joeableframework.ecwms.modules.locin.facade.support.LocinJobGuard;
import com.joeableframework.ecwms.modules.locin.facade.support.LocinJobPutProgress;
import com.joeableframework.ecwms.modules.locin.facade.support.LocinJobPutRecommendation;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.BinOccupancy;
import com.joeableframework.ecwms.modules.stock.capacity.StockCapacity;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockEvent;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.ecwms.modules.stock.ledger.StockLedger;
import com.joeableframework.ecwms.modules.stock.measure.StockMeasure;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class PutawayTest {

    @Test
    void partialTransferConservesActualMeasuresIncludingLastFraction() {
        var amount = new StockMeasure(new BigDecimal("96"), new BigDecimal("0.96"), new BigDecimal("1"),
                new BigDecimal("3"), new BigDecimal("19.2"), new BigDecimal("19"));
        var first = amount.take(new BigDecimal("60"));
        assertEquals(new BigDecimal("0.600000"), first.getPiece());
        assertEquals(new BigDecimal("12.000000"), first.getGross());
        var rest = amount.subtract(first);
        assertEquals(new BigDecimal("0.360000"), rest.getPiece());
        assertEquals(new BigDecimal("36"), rest.getQty());
        assertSame(rest, rest.take(rest.getQty()));
        assertThrows(BusinessException.class, () -> rest.take(new BigDecimal("36.000001")));
        var thirds = new StockMeasure(BigDecimal.valueOf(3), BigDecimal.ONE, null, null, null, null);
        var afterFirst = thirds.subtract(thirds.take(BigDecimal.ONE));
        var afterSecond = afterFirst.subtract(afterFirst.take(BigDecimal.ONE));
        assertEquals(new BigDecimal("0.333333"), afterSecond.getPiece());
    }

    @Test
    void partialPlanReleasesOnlyExecutedQuantityAndReopensOnReversal() {
        var plan = new LocinJobPlanItem();
        plan.setPlanQty(BigDecimal.valueOf(96));
        plan.setPlanPiece(new BigDecimal("0.96"));
        plan.setPutQty(BigDecimal.ZERO);
        plan.setLocinStatus(LocinStatusEnum.ASSIGNED);
        var amount = StockMeasure.outstanding(plan).take(BigDecimal.valueOf(60));
        LocinJobPutProgress.accumulate(plan, amount, false);
        assertEquals(LocinStatusEnum.STORING, plan.getLocinStatus());
        var rest = StockMeasure.outstanding(plan);
        assertEquals(BigDecimal.valueOf(36), rest.getQty());
        LocinJobPutProgress.accumulate(plan, rest, false);
        assertEquals(LocinStatusEnum.STORED, plan.getLocinStatus());
        LocinJobPutProgress.accumulate(plan, rest, true);
        assertEquals(LocinStatusEnum.STORING, plan.getLocinStatus());
        LocinJobPutProgress.accumulate(plan, amount, true);
        assertEquals(LocinStatusEnum.ASSIGNED, plan.getLocinStatus());
        assertThrows(BusinessException.class, () -> LocinJobPutProgress.accumulate(plan, amount, true));
    }

    @Test
    void cancellationOfUnusedPlanIsNotUndoneByAStockReversal() {
        var plan = new LocinJobPlanItem();
        plan.setPlanQty(BigDecimal.TEN);
        plan.setPutQty(BigDecimal.ONE);
        plan.setLocinStatus(LocinStatusEnum.VOID);
        LocinJobPutProgress.accumulate(plan, new StockMeasure(BigDecimal.ONE, null, null, null, null, null), true);
        assertEquals(LocinStatusEnum.VOID, plan.getLocinStatus());
        assertEquals(BigDecimal.ZERO, plan.getPutQty());
    }

    @Test
    void occupancyIncludesOutstandingPlansWithoutDoubleCountingPallets() {
        var bin = new WareBin();
        bin.setEnabled(true);
        bin.setMaxQty(BigDecimal.TEN);
        bin.setMaxPalletQty(BigDecimal.ONE);
        var stock = new BinOccupancy();
        stock.setQty(BigDecimal.valueOf(6));
        stock.setPalletNo("PL1");
        var reserved = new BinOccupancy();
        reserved.setPlanned(true);
        reserved.setPalletNo("PL1");
        reserved.setQty(BigDecimal.valueOf(4));
        var rows = List.of(stock, reserved);
        StockCapacity.checkCapacity(bin, rows);
        reserved.setPalletNo("PL2");
        assertThrows(BusinessException.class, () -> StockCapacity.checkCapacity(bin, rows));
        reserved.setPalletNo(null);
        reserved.setQty(new BigDecimal("4.000001"));
        assertThrows(BusinessException.class, () -> StockCapacity.checkCapacity(bin, rows));
        bin.setMaxQty(null);
        bin.setMaxWeight(BigDecimal.TEN);
        assertThrows(BusinessException.class, () -> StockCapacity.checkCapacity(bin, rows));
        stock.setGross(BigDecimal.ONE);
        reserved.setGross(BigDecimal.ONE);
        StockCapacity.checkCapacity(bin, rows);
        bin.setMaxWeight(BigDecimal.ZERO);
        assertThrows(BusinessException.class, () -> StockCapacity.checkCapacity(bin, rows));
    }

    @Test
    void directPutawayAcceptsAnotherCompliantBinButEnforcesQualityCustomsAndPrecision() {
        var job = new LocinJob();
        job.setWarehouseId("WH");
        job.setBonded(false);
        var unit = new Unit();
        unit.setDecimalPlaces(0);
        var source = new StockItem();
        source.setQtyUnit("007");
        source.setQcStatus(QcStatusEnum.NORMAL);
        var bin = new WareBin();
        bin.setWareZoneId("Z");
        bin.setWarehouseId("WH");
        bin.setEnabled(true);
        var zone = new WareZone();
        zone.setWarehouseId("WH");
        zone.setEnabled(true);
        zone.setWareZoneMode(WareZoneModeEnum.GENERAL);
        zone.setWareZoneType(WareZoneTypeEnum.STORAGE);
        var space = new StockCapacity.Space(Map.of("B02", bin), Map.of("Z", zone), Map.of("007", unit), List.of());
        assertSame(bin, LocinJobPutRecommendation.target(job, source, "B02", BigDecimal.ONE, space));
        assertThrows(BusinessException.class, () -> LocinJobPutRecommendation.target(job, source, "B02", new BigDecimal("0.1"), space));
        assertThrows(BusinessException.class, () -> LocinJobPutRecommendation.target(job, source, "A01", BigDecimal.ONE, space));
        zone.setWareZoneType(WareZoneTypeEnum.QUARANTINE);
        assertThrows(BusinessException.class, () -> LocinJobPutRecommendation.target(job, source, "B02", BigDecimal.ONE, space));
        source.setQcStatus(QcStatusEnum.DEFECTIVE);
        assertSame(bin, LocinJobPutRecommendation.target(job, source, "B02", BigDecimal.ONE, space));
        job.setBonded(true);
        assertThrows(BusinessException.class, () -> LocinJobPutRecommendation.target(job, source, "B02", BigDecimal.ONE, space));
        zone.setWareZoneMode(WareZoneModeEnum.BONDED);
        zone.setEnabled(false);
        assertThrows(BusinessException.class, () -> LocinJobPutRecommendation.target(job, source, "B02", BigDecimal.ONE, space));
    }

    @Test
    void sameSubmissionAfterVersionChangeReturnsOriginalEventWithoutWriting() {
        var posting = mock(LocinJobGuard.class);
        var ledger = mock(StockLedger.class);
        var facade = new LocinJobPutFacade(mock(), posting, ledger, mock(), mock(), mock(), mock(), mock(), mock(), mock(), mock());
        var job = new LocinJob();
        var request = new PutawayParam();
        request.setLocinJobId("JOB");
        request.setEventKey("KEY");
        var completed = new StockEvent();
        completed.setStockEventId("EVENT");
        when(posting.lockJob("JOB")).thenReturn(job);
        when(ledger.find(job, StockChangeEnum.PUTAWAY, "KEY", request)).thenReturn(completed);
        assertEquals("EVENT", facade.doPutaway(request).getData());
        org.mockito.Mockito.verify(posting).lockJob("JOB");
        org.mockito.Mockito.verify(ledger).find(job, StockChangeEnum.PUTAWAY, "KEY", request);
        verifyNoMoreInteractions(posting, ledger);
    }
}
