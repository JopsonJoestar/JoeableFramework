package com.joeableframework.ecwms.modules.locin.facade.support;

import com.joeableframework.ecwms.modules.locin.domain.dto.result.LocinOrderItemRow;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.LocinTotals;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJob;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobTaskItem;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class LocinTotalsCalculator {

    private LocinTotalsCalculator() {
    }

    static BigDecimal sum(List<LocinJobTaskItem> tasks, Function<LocinJobTaskItem, BigDecimal> getter) {
        return tasks.stream().map(getter).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    static List<LocinTotals> order(List<LocinOrderItemRow> rows) {
        return rows.stream().collect(Collectors.groupingBy(LocinOrderItemRow::getQtyUnit))
                .entrySet().stream().map(entry -> {
                    var result = new LocinTotals();
                    result.setUnit(entry.getKey());
                    var items = entry.getValue();
                    result.setOrderQty(items.stream().map(LocinOrderItemRow::getOrderQty).reduce(BigDecimal.ZERO, BigDecimal::add));
                    result.setTaskQty(items.stream().map(LocinOrderItemRow::getTaskQty).reduce(BigDecimal.ZERO, BigDecimal::add));
                    result.setAvailableQty(items.stream().map(LocinOrderItemRow::getAvailableQty).reduce(BigDecimal.ZERO, BigDecimal::add));
                    result.setActQty(items.stream().map(LocinOrderItemRow::getActQty).reduce(BigDecimal.ZERO, BigDecimal::add));
                    result.setPutQty(items.stream().map(LocinOrderItemRow::getPutQty).reduce(BigDecimal.ZERO, BigDecimal::add));
                    return result;
                }).toList();
    }

    public static List<LocinTotals> job(List<LocinJobTaskItem> tasks) {
        return tasks.stream().collect(Collectors.groupingBy(LocinJobTaskItem::getQtyUnit))
                .entrySet().stream().map(entry -> {
                    var result = new LocinTotals();
                    result.setUnit(entry.getKey());
                    var items = entry.getValue();
                    result.setTaskQty(sum(items, LocinJobTaskItem::getTaskQty));
                    result.setActQty(sum(items, LocinJobTaskItem::getActQty));
                    result.setPutQty(sum(items, LocinJobTaskItem::getPutQty));
                    result.setPendingQty(sum(items, task -> Boolean.TRUE.equals(task.getForced())
                            ? BigDecimal.ZERO : task.getTaskQty().subtract(task.getActQty()).max(BigDecimal.ZERO)));
                    result.setPendingPutQty(result.getActQty().subtract(result.getPutQty()));
                    return result;
                }).toList();
    }

    /** 同一维度存在不同单位时保留明细分组，单头不写混合合计。 */
    public static void fill(LocinJob job, List<LocinJobTaskItem> tasks) {
        job.setQtyUnit(singleUnit(tasks, LocinJobTaskItem::getQtyUnit));
        job.setPieceUnit(singleUnit(tasks, LocinJobTaskItem::getPieceUnit));
        job.setVolumeUnit(singleUnit(tasks, LocinJobTaskItem::getVolumeUnit));
        job.setWeightUnit(singleUnit(tasks, LocinJobTaskItem::getWeightUnit));
        job.setTotalQty(job.getQtyUnit() == null ? null : sum(tasks, LocinJobTaskItem::getTaskQty));
        job.setTotalPiece(job.getPieceUnit() == null ? null : sum(tasks, LocinJobTaskItem::getTaskPiece));
        job.setTotalVolume(job.getVolumeUnit() == null ? null : sum(tasks, LocinJobTaskItem::getTaskVolume));
        job.setTotalGrossWeight(job.getWeightUnit() == null ? null : sum(tasks, LocinJobTaskItem::getTaskGrossWeight));
        job.setTotalNetWeight(job.getWeightUnit() == null ? null : sum(tasks, LocinJobTaskItem::getTaskNetWeight));
    }

    private static String singleUnit(List<LocinJobTaskItem> tasks, Function<LocinJobTaskItem, String> getter) {
        var units = tasks.stream().map(getter).filter(Objects::nonNull).distinct().toList();
        return units.size() == 1 ? units.getFirst() : null;
    }
}
