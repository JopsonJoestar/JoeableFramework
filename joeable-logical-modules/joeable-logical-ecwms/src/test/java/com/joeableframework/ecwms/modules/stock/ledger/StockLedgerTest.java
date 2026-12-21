package com.joeableframework.ecwms.modules.stock.ledger;

import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import com.joeableframework.ecwms.common.enums.StockChangeEnum;
import com.joeableframework.ecwms.common.enums.StockStageEnum;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockEvent;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockEventItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockUsed;
import com.joeableframework.ecwms.modules.stock.measure.StockMeasure;
import com.joeableframework.ecwms.modules.stock.service.IStockEventItemService;
import com.joeableframework.ecwms.modules.stock.service.IStockEventService;
import com.joeableframework.ecwms.modules.stock.service.IStockItemService;
import com.joeableframework.ecwms.modules.stock.service.IStockUsedService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class StockLedgerTest {

    private final IStockEventItemService lines = mock(IStockEventItemService.class);
    private final IStockItemService balances = mock(IStockItemService.class);
    private final IStockUsedService holds = mock(IStockUsedService.class);
    private final StockLedger ledger = new StockLedger(mock(IStockEventService.class), lines, balances, holds,
            JsonMapper.builder().build());

    private StockItem balance(StockStageEnum stage, int qty) {
        var row = new StockItem();
        row.setWarehouseId("wh");
        row.setStockOriginId("source");
        row.setSkuId("sku");
        row.setShipperId("owner");
        row.setEntrusterId("client");
        row.setStockStage(stage);
        row.setQcStatus(QcStatusEnum.NORMAL);
        row.setStockQty(BigDecimal.valueOf(qty));
        row.setStockPiece(BigDecimal.valueOf(qty, 2));
        row.setUsedQty(BigDecimal.ZERO);
        row.setFrozenQty(BigDecimal.ZERO);
        return row;
    }

    private StockEvent event() {
        var event = new StockEvent();
        event.setWarehouseId("wh");
        when(balances.save(any(StockItem.class))).thenReturn(true);
        when(balances.updateById(any(StockItem.class))).thenReturn(true);
        when(lines.save(any())).thenReturn(true);
        return event;
    }

    @Test
    void reserveThenPickAndLoadOnlyReducesOnHandAtLoading() {
        var event = event();
        var source = balance(StockStageEnum.STORED, 100);
        source.setStockItemId("a");
        source.setUsedQty(BigDecimal.valueOf(20));
        source.setFrozenQty(BigDecimal.TEN);
        var box = balance(StockStageEnum.REVIEW, 60);
        when(balances.save(box)).thenAnswer(invocation -> {
            box.setStockItemId("r");
            return true;
        });
        when(holds.save(any())).thenAnswer(invocation -> {
            StockUsed hold = invocation.getArgument(0);
            hold.setStockUsedId("hold-" + hold.getStockItemId());
            return true;
        });
        when(holds.updateById(any(StockUsed.class))).thenReturn(true);
        assertThatThrownBy(() -> ledger.reserve(event, 1, source, BigDecimal.valueOf(71), "t", "p"))
                .isInstanceOf(BusinessException.class);
        var hold = ledger.reserve(event, 1, source, BigDecimal.valueOf(60), "t", "p");
        when(holds.getByTaskAndStockForUpdate(any(), any())).thenReturn(Optional.of(hold)).thenReturn(Optional.empty());
        var staged = ledger.pick(event, 1, source, box, "t", "p");
        assertThat(hold.getUsedQty()).isZero();
        assertThat(hold.getOutQty()).isEqualByComparingTo("60");
        assertThat(source.getUsedQty()).isEqualByComparingTo("20");
        assertThat(box.getUsedQty()).isEqualByComparingTo("60");
        assertThat(source.getStockQty().add(box.getStockQty())).isEqualByComparingTo("100");
        when(holds.getByTaskAndStockForUpdate(any(), any())).thenReturn(Optional.of(staged));
        ledger.load(event, 1, box, StockMeasure.remaining(box).take(BigDecimal.valueOf(35)), "t", "l1");
        assertThat(box.getStockQty()).isEqualByComparingTo("25");
        assertThat(staged.getUsedQty()).isEqualByComparingTo("25");
        ledger.load(event, 1, box, StockMeasure.remaining(box), "t", "l2");
        assertThat(box.getStockQty()).isZero();
        assertThat(staged.getUsedQty()).isZero();
        assertThat(staged.getLoadQty()).isEqualByComparingTo("60");
        assertThat(source.getStockQty()).isEqualByComparingTo("40");
        assertThat(source.getStockPiece()).isEqualByComparingTo("0.4");
        var events = ArgumentCaptor.forClass(StockEventItem.class);
        verify(lines, times(5)).save(events.capture());
        assertThat(events.getAllValues()).extracting(StockEventItem::getChangeType).containsExactly(
                StockChangeEnum.RESERVE, StockChangeEnum.PICK, StockChangeEnum.STAGE, StockChangeEnum.LOAD, StockChangeEnum.LOAD);
        for (var row : events.getAllValues()) {
            assertThat(row.getBeforeQty().add(row.getDeltaQty())).isEqualByComparingTo(row.getAfterQty());
            assertThat(row.getBeforeUsedQty().add(row.getDeltaUsedQty())).isEqualByComparingTo(row.getAfterUsedQty());
        }
    }

    @Test
    void rollbackAndReleaseReuseTheOriginalHoldWithoutDoubleCounting() {
        var event = event();
        var source = balance(StockStageEnum.STORED, 80);
        source.setStockItemId("a");
        var staged = balance(StockStageEnum.REVIEW, 20);
        staged.setStockItemId("r");
        when(holds.save(any())).thenReturn(true);
        when(holds.updateById(any(StockUsed.class))).thenReturn(true);
        var sourceHold = ledger.reserve(event, 1, source, BigDecimal.valueOf(20), "t", "p");
        sourceHold.setStockUsedId("original");
        var reviewHold = new StockUsed();
        reviewHold.setStockUsedId("staged");
        reviewHold.setUsedQty(BigDecimal.valueOf(20));
        reviewHold.setOutQty(BigDecimal.ZERO);
        staged.setUsedQty(reviewHold.getUsedQty());
        when(holds.getByTaskAndStockForUpdate(any(), any())).thenReturn(Optional.of(reviewHold)).thenReturn(Optional.of(sourceHold));
        ledger.rollbackPick(event, 1, source, staged, "t", "p");
        assertThat(staged.getStockQty()).isZero();
        assertThat(source.getStockQty()).isEqualByComparingTo("100");
        assertThat(source.getUsedQty()).isEqualByComparingTo("40");
        ledger.release(event, 1, source, BigDecimal.valueOf(40), "t", "p");
        assertThat(sourceHold.getUsedQty()).isZero();
        assertThat(source.getUsedQty()).isZero();
        assertThat(ledger.reserve(event, 1, source, BigDecimal.TEN, "t", "q")).isSameAs(sourceHold);
        assertThat(sourceHold.getUsedQty()).isEqualByComparingTo("10");
        verify(holds).save(any());
    }

    @Test
    void moveReservationIsDebitedByExecutionAndOnlyTheRemainderIsReleased() {
        var source = balance(StockStageEnum.STORED, 100);
        source.setStockItemId("source");
        source.setFrozenQty(BigDecimal.TEN);
        when(holds.save(any())).thenReturn(true);
        when(holds.updateById(any(StockUsed.class))).thenReturn(true);
        var event = event();
        var hold = ledger.lock(event, 1, source, BigDecimal.valueOf(60), "plan");
        when(holds.getByMoveAndStockForUpdate(any(), any())).thenReturn(Optional.of(hold));
        assertThat(source.getUsedQty()).isEqualByComparingTo("60");
        assertThat(source.getStockQty()).isEqualByComparingTo("100");
        var target = balance(StockStageEnum.STORED, 20);
        ledger.move(event, 1, source, target, "plan", true);
        assertThat(source.getUsedQty()).isEqualByComparingTo("40");
        assertThat(source.getStockQty()).isEqualByComparingTo("80");
        assertThat(source.getStockPiece().add(target.getStockPiece())).isEqualByComparingTo("1");
        ledger.unlock(event, 3, source, "plan");
        assertThat(hold.getOutQty()).isEqualByComparingTo("20");
        assertThat(hold.getReleaseQty()).isEqualByComparingTo("40");
        assertThat(hold.getUsedQty()).isZero();
        assertThat(source.getUsedQty()).isZero();
        assertThat(source.getFrozenQty()).isEqualByComparingTo("10");
        var captor = ArgumentCaptor.forClass(StockEventItem.class);
        verify(lines, times(4)).save(captor.capture());
        var rows = captor.getAllValues();
        assertThat(rows).extracting(StockEventItem::getChangeType).containsExactly(StockChangeEnum.LOCK,
                StockChangeEnum.REMOVE, StockChangeEnum.PLACE, StockChangeEnum.UNLOCK);
        assertThat(rows.get(1).getPairNo()).isEqualTo(rows.get(2).getPairNo());
        for (var row : rows) {
            assertThat(row.getBeforeQty().add(row.getDeltaQty())).isEqualByComparingTo(row.getAfterQty());
            assertThat(row.getBeforeUsedQty().add(row.getDeltaUsedQty())).isEqualByComparingTo(row.getAfterUsedQty());
        }
    }

    @Test
    void freezeAndReleaseNeverMoveGoodsOrChangeMeasuredTotals() {
        var stock = balance(StockStageEnum.STORED, 100);
        var event = event();
        ledger.freeze(event, 1, stock, BigDecimal.TEN, "f");
        ledger.freeze(event, 2, stock, BigDecimal.valueOf(-4), "f");
        assertThat(stock.getFrozenQty()).isEqualByComparingTo("6");
        assertThat(stock.getStockQty()).isEqualByComparingTo("100");
        assertThat(stock.getStockPiece()).isEqualByComparingTo("1");
        var captor = ArgumentCaptor.forClass(StockEventItem.class);
        verify(lines, times(2)).save(captor.capture());
        for (var row : captor.getAllValues()) {
            assertThat(row.getDeltaQty()).isZero();
            assertThat(row.getBeforeFrozenQty().add(row.getDeltaFrozenQty())).isEqualByComparingTo(row.getAfterFrozenQty());
        }
        assertThatThrownBy(() -> ledger.freeze(event, 3, stock, BigDecimal.valueOf(-7), "f"))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void distinctGainAndLossKeepTheirOwnOriginsAndRoundingRemainders() {
        var stock = balance(StockStageEnum.STORED, 3);
        stock.setStockPiece(BigDecimal.ONE);
        var event = event();
        ledger.loss(event, 1, stock, BigDecimal.ONE, "lost");
        assertThat(stock.getStockPiece()).isEqualByComparingTo("0.666667");
        var gain = balance(StockStageEnum.STORED, 1);
        gain.setStockOriginId("fromCount");
        ledger.gain(event, 2, gain, "found");
        var captor = ArgumentCaptor.forClass(StockEventItem.class);
        verify(lines, times(2)).save(captor.capture());
        assertThat(captor.getAllValues()).extracting(StockEventItem::getStockOriginId)
                .containsExactly("source", "fromCount");
        stock.setUsedQty(BigDecimal.ONE);
        assertThatThrownBy(() -> ledger.loss(event, 3, stock, BigDecimal.valueOf(2), "lost"))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void createsPairedEntriesAndPreservesUnits() {
        var source = balance(StockStageEnum.RECEIVING, 96);
        source.setStockItemId("in");
        var target = balance(StockStageEnum.STORED, 60);
        var event = new StockEvent();
        event.setWarehouseId("wh");
        when(balances.save(target)).thenReturn(true);
        when(balances.updateById(source)).thenReturn(true);
        when(lines.save(any())).thenReturn(true);
        ledger.transfer(event, 1, source, target, "put");
        assertThat(source.getStockQty()).isEqualByComparingTo("36");
        assertThat(source.getStockPiece()).isEqualByComparingTo("0.36");
        var captor = ArgumentCaptor.forClass(StockEventItem.class);
        verify(lines, times(2)).save(captor.capture());
        var pair = captor.getAllValues();
        assertThat(pair.getFirst().getPairNo()).isEqualTo(pair.getLast().getPairNo());
        assertThat(pair.getFirst().getDeltaQty().add(pair.getLast().getDeltaQty())).isZero();
        assertThat(pair.getFirst().getDeltaPiece().add(pair.getLast().getDeltaPiece())).isZero();
    }

    @Test
    void rejectsCrossOwnerAndInsufficientStockBeforeWritingLedger() {
        var source = balance(StockStageEnum.RECEIVING, 100);
        var target = balance(StockStageEnum.STORED, 100);
        target.setShipperId("other");
        assertThatThrownBy(() -> ledger.transfer(new StockEvent(), 1, source, target, "put"))
                .isInstanceOf(BusinessException.class);
        target.setShipperId("owner");
        source.setFrozenQty(BigDecimal.TEN);
        assertThatThrownBy(() -> ledger.transfer(new StockEvent(), 1, source, target, "put"))
                .isInstanceOf(BusinessException.class);
        verifyNoInteractions(balances, lines);
    }
}
