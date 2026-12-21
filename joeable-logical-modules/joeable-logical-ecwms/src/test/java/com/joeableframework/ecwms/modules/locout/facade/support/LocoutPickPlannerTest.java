package com.joeableframework.ecwms.modules.locout.facade.support;

import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocoutStatusEnum;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.PlanSourceParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.PlanSourceRow;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.TaskPlanResult;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJob;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobTaskItem;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.Allocation;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.RuleTrial;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LocoutPickPlannerTest {

    @Test
    void rejectsPartialRuleAllocationsAndDeduplicatesSourcesWhenComplete() {
        var result = new TaskPlanResult();
        var trial = new RuleTrial();
        var sources = Map.of("A", source("A", "60"), "B", source("B", "40"));
        trial.setAllocations(List.of(allocate("A", "60"), allocate("B", "20")));
        trial.setRemaining(new BigDecimal("20"));
        LocoutPickPlanner.allocateRule(result, trial, sources);
        assertThat(result.getSuccess()).isFalse();
        assertThat(result.getRemaining()).isEqualByComparingTo("20");
        assertThat(result.getSources()).isEmpty();

        trial.setAllocations(List.of(allocate("A", "60"), allocate("B", "30"), allocate("B", "10")));
        trial.setRemaining(BigDecimal.ZERO);
        LocoutPickPlanner.allocateRule(result, trial, sources);
        assertThat(result.getSuccess()).isTrue();
        assertThat(result.getSources()).extracting(PlanSourceRow::getStockItemId).containsExactly("A", "B");
        assertThat(result.getSources().getFirst().getQty()).isEqualByComparingTo("60");
        assertThat(result.getSources().getLast().getQty()).isEqualByComparingTo("40");
    }

    @Test
    void manualSelectionRequiresCompleteQuantityAndUniqueEligibleStock() {
        var result = new TaskPlanResult();
        var required = new BigDecimal("100");
        var a = select("A", "60");
        var b = select("B", "40");
        LocoutPickPlanner.allocateManual(result, required, Map.of("A", source("A", "60"), "B", source("B", "40")), List.of(a, b));
        assertThat(result.getSuccess()).isTrue();
        LocoutPickPlanner.allocateManual(result, required, Map.of("A", source("A", "80")), List.of(a));
        assertThat(result.getSuccess()).isFalse();
        assertThat(result.getRemaining()).isEqualByComparingTo("20");
        for (var invalid : List.of(List.of(a, a), List.of(b), List.of(select("A", "80.000001")))) {
            assertThatThrownBy(() -> LocoutPickPlanner.allocateManual(result, required, Map.of("A", source("A", "80")), invalid))
                    .isInstanceOf(BusinessException.class);
        }
    }

    @Test
    void planEligibilityDependsOnSelectedTaskWhenJobIsAlreadyPicking() {
        var job = new LocoutJob();
        job.setLocoutStatus(LocoutStatusEnum.PICKING);
        var task = new LocoutJobTaskItem();
        task.setLocoutStatus(LocoutStatusEnum.AUDITED);
        task.setPlanQty(BigDecimal.ZERO);
        LocoutTaskAllocator.requireUnplanned(job, task);
        task.setPlanQty(BigDecimal.ONE);
        assertThatThrownBy(() -> LocoutTaskAllocator.requireUnplanned(job, task)).isInstanceOf(BusinessException.class);
        task.setPlanQty(BigDecimal.ZERO);
        job.setLocoutJobWaveId("wave");
        assertThatThrownBy(() -> LocoutTaskAllocator.requireUnplanned(job, task)).isInstanceOf(BusinessException.class);
    }

    private Allocation allocate(String id, String qty) {
        return new Allocation(id, "bin", new BigDecimal(qty), "LOOSE", List.of());
    }

    private PlanSourceRow source(String id, String qty) {
        var row = new PlanSourceRow();
        row.setStockItemId(id);
        row.setAvailableQty(new BigDecimal(qty));
        return row;
    }

    private PlanSourceParam select(String id, String qty) {
        var row = new PlanSourceParam();
        row.setStockItemId(id);
        row.setQty(new BigDecimal(qty));
        return row;
    }
}
