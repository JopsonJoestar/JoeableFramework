package com.joeableframework.ecwms.modules.locout.facade.support;

import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocoutOrderStatusEnum;
import com.joeableframework.ecwms.common.enums.LocoutStatusEnum;
import com.joeableframework.ecwms.common.enums.WaveStatusEnum;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJob;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobPickItem;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobReviewItem;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobTaskItem;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutLoadItem;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutOrderItem;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LocoutProgressTest {

    @Test
    void dispatchTracksApprovedDemandAndNotLoadedQuantities() {
        var first = new LocoutOrderItem();
        var second = new LocoutOrderItem();
        var items = List.of(first, second);
        first.setLocoutStatus(LocoutOrderProgress.lineStatus(BigDecimal.valueOf(100), BigDecimal.valueOf(60)));
        second.setLocoutStatus(LocoutOrderProgress.lineStatus(BigDecimal.ONE, BigDecimal.ONE));
        assertThat(LocoutOrderProgress.status(items)).isEqualTo(LocoutOrderStatusEnum.ASSIGNING);
        first.setLocoutStatus(LocoutOrderProgress.lineStatus(BigDecimal.valueOf(100), new BigDecimal("100.000000")));
        assertThat(LocoutOrderProgress.status(items)).isEqualTo(LocoutOrderStatusEnum.ASSIGNED);
        first.setLocoutStatus(LocoutOrderProgress.lineStatus(BigDecimal.TEN, BigDecimal.ZERO));
        second.setLocoutStatus(LocoutOrderStatusEnum.AUDITED);
        assertThat(LocoutOrderProgress.status(items)).isEqualTo(LocoutOrderStatusEnum.AUDITED);
        assertThatThrownBy(() -> LocoutOrderProgress.lineStatus(BigDecimal.ONE, BigDecimal.TEN))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void recomputesMixedStagesAndRejectsAnIncompleteAllocation() {
        var task = new LocoutJobTaskItem();
        task.setTaskQty(BigDecimal.valueOf(100));
        task.setQtyUnit("035");
        var next = new LocoutJobTaskItem();
        next.setTaskQty(BigDecimal.ONE);
        next.setQtyUnit("011");
        LocoutTaskProgress.task(next, List.of(), List.of());
        var rows = List.of(task, next);
        var pick = new LocoutJobPickItem();
        pick.setPlanQty(BigDecimal.valueOf(80));
        assertThatThrownBy(() -> LocoutTaskProgress.task(task, List.of(pick), List.of()))
                .isInstanceOf(BusinessException.class);
        var second = new LocoutJobPickItem();
        second.setPlanQty(BigDecimal.valueOf(20));
        var picks = List.of(pick, second);
        LocoutTaskProgress.task(task, picks, List.of());
        assertThat(LocoutJobProgress.status(rows)).isEqualTo(LocoutStatusEnum.ALLOCATING);
        pick.setPickQty(pick.getPlanQty());
        second.setPickQty(second.getPlanQty());
        LocoutTaskProgress.task(task, picks, List.of());
        assertThat(task.getLocoutStatus()).isEqualTo(LocoutStatusEnum.PICKED);
        assertThat(LocoutJobProgress.status(rows)).isEqualTo(LocoutStatusEnum.PICKING);
        assertThat(next.getLocoutStatus()).isEqualTo(LocoutStatusEnum.AUDITED);
        LocoutTaskProgress.task(task, List.of(), List.of());
        assertThat(LocoutJobProgress.status(rows)).isEqualTo(LocoutStatusEnum.AUDITED);
    }

    @Test
    void partialAndFinalLoadsRollUpToTheOriginalJob() {
        var task = new LocoutJobTaskItem();
        task.setTaskQty(BigDecimal.valueOf(60));
        var pick = new LocoutJobPickItem();
        pick.setPlanQty(task.getTaskQty());
        pick.setPickQty(task.getTaskQty());
        var review = new LocoutJobReviewItem();
        review.setReviewQty(task.getTaskQty());
        var loads = new java.util.ArrayList<LocoutLoadItem>();
        var statuses = List.of(LocoutStatusEnum.REVIEWED, LocoutStatusEnum.LOADING, LocoutStatusEnum.LOADED);
        for (int qty : List.of(0, 40, 20)) {
            if (qty > 0) {
                var load = new LocoutLoadItem();
                load.setLoadQty(BigDecimal.valueOf(qty));
                loads.add(load);
            }
            LocoutTaskProgress.review(review, loads);
            LocoutTaskProgress.pick(pick, List.of(review));
            LocoutTaskProgress.task(task, List.of(pick), List.of(review));
            var expected = statuses.get(loads.size());
            assertThat(review.getLocoutStatus()).isEqualTo(expected);
            assertThat(pick.getLocoutStatus()).isEqualTo(expected);
            assertThat(task.getLocoutStatus()).isEqualTo(expected);
            assertThat(LocoutJobProgress.status(List.of(task))).isEqualTo(expected);
        }
        assertThatThrownBy(() -> LocoutTaskProgress.review(review, List.of(loads.getFirst(), loads.getFirst())))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void replacingAStockSourcePersistsItsNewMeasuresEvenWhenPlannedQtyIsUnchanged() {
        var task = new LocoutJobTaskItem();
        task.setTaskQty(BigDecimal.TEN);
        var line = new LocoutJobPickItem();
        line.setPlanQty(task.getTaskQty());
        line.setPlanGrossWeight(BigDecimal.ONE);
        var picks = List.of(line);
        assertThat(LocoutTaskProgress.task(task, picks, List.of())).isTrue();
        assertThat(LocoutTaskProgress.task(task, picks, List.of())).isFalse();
        line.setPlanGrossWeight(new BigDecimal("1.250000"));
        assertThat(LocoutTaskProgress.task(task, picks, List.of())).isTrue();
        assertThat(task.getPlanGrossWeight()).isEqualByComparingTo("1.25");
        assertThat(task.getPlanQty()).isEqualByComparingTo("10");
    }

    @Test
    void completedJobsRemainPickedForWaveProgress() {
        var a = new LocoutJob();
        var b = new LocoutJob();
        a.setLocoutStatus(LocoutStatusEnum.ALLOCATED);
        b.setLocoutStatus(LocoutStatusEnum.ALLOCATED);
        assertThat(LocoutWaveProgress.status(List.of(a, b))).isEqualTo(WaveStatusEnum.AUDITED);
        a.setLocoutStatus(LocoutStatusEnum.LOADED);
        assertThat(LocoutWaveProgress.status(List.of(a, b))).isEqualTo(WaveStatusEnum.PICKING);
        b.setLocoutStatus(LocoutStatusEnum.PICKED);
        assertThat(LocoutWaveProgress.status(List.of(a, b))).isEqualTo(WaveStatusEnum.PICKED);
    }
}
