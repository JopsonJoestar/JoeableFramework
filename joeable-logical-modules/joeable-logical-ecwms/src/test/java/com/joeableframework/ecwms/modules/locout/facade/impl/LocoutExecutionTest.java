package com.joeableframework.ecwms.modules.locout.facade.impl;

import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import com.joeableframework.ecwms.modules.locout.domain.LocoutPickGroupKey;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ExecutionLineParam;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJob;
import com.joeableframework.ecwms.modules.locout.facade.support.LocoutJobGuard;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockOrigin;
import com.joeableframework.ecwms.modules.stock.measure.StockMeasure;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LocoutExecutionTest {

    @Test
    void loadingFortyThenTwentyConsumesExactlyTheFullReview() {
        var all = new StockMeasure(BigDecimal.valueOf(60), BigDecimal.valueOf(3), BigDecimal.ONE,
                BigDecimal.TEN, BigDecimal.valueOf(99), BigDecimal.valueOf(60));
        var first = LocoutLoadFacade.byPiece(all, BigDecimal.valueOf(2), 3);
        var remaining = all.subtract(first);
        var last = LocoutLoadFacade.byPiece(remaining, BigDecimal.ONE, 3);
        assertThat(first.getQty()).isEqualByComparingTo("40");
        assertThat(last.getQty()).isEqualByComparingTo("20");
        assertThat(first.getArea().add(last.getArea())).isEqualByComparingTo("1");
        assertThat(first.getVolume().add(last.getVolume())).isEqualByComparingTo("10");
        assertThat(first.getGross().add(last.getGross())).isEqualByComparingTo("99");
        assertThat(first.getNet().add(last.getNet())).isEqualByComparingTo("60");
        assertThat(last).isSameAs(remaining);
    }

    @Test
    void partialLoadingRejectsOverdraftMissingConversionAndSubunitQuantities() {
        var all = new StockMeasure(BigDecimal.ONE, BigDecimal.valueOf(2), null, null, null, null);
        var unknown = new StockMeasure(BigDecimal.ONE, null, null, null, null, null);
        assertThatThrownBy(() -> LocoutLoadFacade.byPiece(all, BigDecimal.ONE, 0)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> LocoutLoadFacade.byPiece(all, BigDecimal.TEN, 6)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> LocoutLoadFacade.byPiece(unknown, BigDecimal.ONE, 6)).isInstanceOf(BusinessException.class);
        assertThat(LocoutLoadFacade.byPiece(all, BigDecimal.ONE, 1).getQty()).isEqualByComparingTo("0.5");
    }

    @Test
    void waveRequiresOneCarrierWarehouseClientAndCustomsMode() {
        var first = new LocoutJob();
        var next = new LocoutJob();
        first.setWarehouseId("WH");
        first.setCarrierId("C");
        first.setEntrusterId("E");
        first.setBonded(false);
        next.setWarehouseId("WH");
        next.setCarrierId("C");
        next.setEntrusterId("E");
        next.setBonded(false);
        LocoutWaveFacade.requireSameScope(first, next);
        next.setBonded(true);
        assertThatThrownBy(() -> LocoutWaveFacade.requireSameScope(first, next)).isInstanceOf(BusinessException.class);
        next.setBonded(false);
        next.setCarrierId("B");
        assertThatThrownBy(() -> LocoutWaveFacade.requireSameScope(first, next)).isInstanceOf(BusinessException.class);
        next.setCarrierId("C");
        next.setEntrusterId("B");
        assertThatThrownBy(() -> LocoutWaveFacade.requireSameScope(first, next)).isInstanceOf(BusinessException.class);
        next.setEntrusterId("E");
        next.setWarehouseId("OTHER");
        assertThatThrownBy(() -> LocoutWaveFacade.requireSameScope(first, next)).isInstanceOf(BusinessException.class);
    }

    @Test
    void combinedPicksCanSpanReceiptsButNeverOwnersBinsQualityOrPallets() {
        var stock = new StockItem();
        stock.setShipperId("A");
        stock.setWareBinId("B1");
        stock.setPalletNo("P1");
        stock.setQcStatus(QcStatusEnum.NORMAL);
        var origin = new StockOrigin();
        origin.setBatchNo("DAY");
        var group = LocoutPickGroupKey.of(stock, origin);
        origin.setStockOriginId("second");
        assertThat(LocoutPickGroupKey.of(stock, origin)).isEqualTo(group);
        stock.setShipperId("B");
        assertThat(LocoutPickGroupKey.of(stock, origin)).isNotEqualTo(group);
        stock.setShipperId("A");
        stock.setWareBinId("B2");
        assertThat(LocoutPickGroupKey.of(stock, origin)).isNotEqualTo(group);
        stock.setWareBinId("B1");
        stock.setQcStatus(QcStatusEnum.DEFECTIVE);
        assertThat(LocoutPickGroupKey.of(stock, origin)).isNotEqualTo(group);
        stock.setQcStatus(QcStatusEnum.NORMAL);
        stock.setPalletNo("P2");
        assertThat(LocoutPickGroupKey.of(stock, origin)).isNotEqualTo(group);
    }

    @Test
    void rejectDuplicateLineAndStaleVersionBeforeAnyStockWrite() {
        var line = new ExecutionLineParam();
        line.setId("pick");
        line.setVersion(1L);
        assertThatThrownBy(() -> LocoutJobGuard.versions(List.of(line, line))).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> LocoutJobGuard.requireVersion(1L, 2L)).isInstanceOf(BusinessException.class);
    }
}
