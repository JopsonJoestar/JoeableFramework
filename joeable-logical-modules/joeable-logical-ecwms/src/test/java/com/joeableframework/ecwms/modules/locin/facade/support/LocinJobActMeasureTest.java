package com.joeableframework.ecwms.modules.locin.facade.support;

import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocinStatusEnum;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Sku;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.ReceiveItemParam;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobActItem;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobTaskItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LocinJobActMeasureTest {

    private final LocinJobActMeasure measure = new LocinJobActMeasure(JsonMapper.builder().build());

    private LocinJobTaskItem task() {
        var task = new LocinJobTaskItem();
        task.setTaskPiece(BigDecimal.ONE);
        task.setTaskQty(new BigDecimal("100"));
        task.setWeightUnit("035");
        task.setTaskGrossWeight(new BigDecimal("20"));
        return task;
    }

    private StockItem register(LocinJobTaskItem task, LocinJobActItem act, String qty) {
        var item = new ReceiveItemParam();
        item.setQty(new BigDecimal(qty));
        var row = new StockItem();
        measure.calculate(task, new Sku(), item, 0);
        LocinJobActMeasure.accumulate(act, task, row, item);
        return row;
    }

    @Test
    void splitsPhysicalMeasurementsAndReopensAfterReversal() {
        var task = task();
        var act = new LocinJobActItem();
        var good = register(task, act, "96");
        var damaged = register(task, act, "4");
        assertThat(good.getStockPiece()).isEqualByComparingTo("0.96");
        assertThat(good.getStockGrossWeight()).isEqualByComparingTo("19.2");
        assertThat(damaged.getStockPiece()).isEqualByComparingTo("0.04");
        assertThat(damaged.getStockGrossWeight()).isEqualByComparingTo("0.8");
        assertThat(act.getActPiece()).isEqualByComparingTo("1");
        assertThat(act.getActGrossWeight()).isEqualByComparingTo("20");
        assertThat(LocinJobProgress.taskStatus(task)).isEqualTo(LocinStatusEnum.RECEIVED);
        LocinJobActMeasure.undo(task, act);
        assertThat(task.getActPiece()).isZero();
        assertThat(LocinJobProgress.taskStatus(task)).isEqualTo(LocinStatusEnum.AUDITED);
    }

    @Test
    void roundsCumulativeQuantitiesAndKeepsManualMeasurements() {
        var task = task();
        task.setTaskQty(new BigDecimal("3"));
        for (int i = 0; i < 3; i++) {
            register(task, new LocinJobActItem(), "1");
        }
        assertThat(task.getActPiece()).isEqualByComparingTo("1");
        assertThat(task.getActGrossWeight()).isEqualByComparingTo("20");
        var item = new ReceiveItemParam();
        item.setQty(BigDecimal.ONE);
        item.setGrossWeight(new BigDecimal("2.3"));
        measure.calculate(task, new Sku(), item, 0);
        assertThat(item.getGrossWeight()).isEqualByComparingTo("2.3");
    }

    @Test
    void honorsPrecisionAndUsesOnlyReliablePackRatios() {
        var task = task();
        task.setTaskPiece(null);
        task.setPieceUnit("120");
        task.setPackSnapshot("{\"outerUnit\":\"120\",\"outerQty\":100}");
        assertThat(register(task, new LocinJobActItem(), "10").getStockPiece()).isEqualByComparingTo("0.1");
        assertThatThrownBy(() -> register(task, new LocinJobActItem(), "0.25")).isInstanceOf(BusinessException.class);
        task.setPackSnapshot(null);
        assertThatThrownBy(() -> register(task, new LocinJobActItem(), "1")).isInstanceOf(BusinessException.class);
    }

    @Test
    void shortReceiptAndPartialPutawayDoNotHideUnfinishedWork() {
        var task = task();
        var act = new LocinJobActItem();
        register(task, act, "94");
        register(task, act, "4");
        task.setPutQty(new BigDecimal("94"));
        assertThat(LocinJobProgress.jobStatus(List.of(task))).isEqualTo(LocinStatusEnum.RECEIVING);
        task.setForced(true);
        assertThat(LocinJobProgress.jobStatus(List.of(task))).isEqualTo(LocinStatusEnum.STORING);
        task.setPutQty(new BigDecimal("98"));
        assertThat(LocinJobProgress.jobStatus(List.of(task))).isEqualTo(LocinStatusEnum.STORED);
        var extra = task();
        register(extra, new LocinJobActItem(), "105");
        assertThat(extra.getActPiece()).isEqualByComparingTo("1.05");
        assertThat(LocinJobProgress.jobStatus(List.of(extra))).isEqualTo(LocinStatusEnum.RECEIVED);
        assertThat(LocinJobProgress.jobStatus(List.of(extra, task))).isEqualTo(LocinStatusEnum.STORING);
    }
}
