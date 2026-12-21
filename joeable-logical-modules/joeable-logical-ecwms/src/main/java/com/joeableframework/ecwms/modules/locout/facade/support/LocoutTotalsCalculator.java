package com.joeableframework.ecwms.modules.locout.facade.support;

import com.joeableframework.ecwms.modules.locout.domain.dto.result.LocoutOrderItemRow;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.LocoutTotals;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJob;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobTaskItem;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class LocoutTotalsCalculator {

    private LocoutTotalsCalculator() {
    }

    static List<LocoutTotals> order(List<LocoutOrderItemRow> rows) {
        return rows.stream().collect(Collectors.groupingBy(LocoutOrderItemRow::getQtyUnit))
                .entrySet().stream().map(entry -> {
                    var result = new LocoutTotals();
                    result.setUnit(entry.getKey());
                    var items = entry.getValue();
                    result.setOrderQty(items.stream().map(LocoutOrderItemRow::getOrderQty).reduce(BigDecimal.ZERO, BigDecimal::add));
                    result.setTaskQty(items.stream().map(LocoutOrderItemRow::getTaskQty).reduce(BigDecimal.ZERO, BigDecimal::add));
                    result.setAvailableQty(items.stream().map(LocoutOrderItemRow::getAvailableQty).reduce(BigDecimal.ZERO, BigDecimal::add));
                    result.setPlanQty(sum(items, LocoutOrderItemRow::getPlanQty));
                    result.setPickQty(sum(items, LocoutOrderItemRow::getPickQty));
                    result.setReviewQty(sum(items, LocoutOrderItemRow::getReviewQty));
                    result.setLoadQty(sum(items, LocoutOrderItemRow::getLoadQty));
                    return result;
                }).toList();
    }

    static List<LocoutTotals> job(List<LocoutJobTaskItem> tasks) {
        return tasks.stream().collect(Collectors.groupingBy(LocoutJobTaskItem::getQtyUnit))
                .entrySet().stream().map(entry -> {
                    var result = new LocoutTotals();
                    result.setUnit(entry.getKey());
                    var items = entry.getValue();
                    result.setTaskQty(sum(items, LocoutJobTaskItem::getTaskQty));
                    result.setPlanQty(sum(items, LocoutJobTaskItem::getPlanQty));
                    result.setPickQty(sum(items, LocoutJobTaskItem::getPickQty));
                    result.setReviewQty(sum(items, LocoutJobTaskItem::getReviewQty));
                    result.setLoadQty(sum(items, LocoutJobTaskItem::getLoadQty));
                    return result;
                }).toList();
    }

    /** 同一维度存在不同单位时保留明细分组，单头不写混合合计。 */
    public static void fill(LocoutJob job, List<LocoutJobTaskItem> tasks) {
        job.setQtyUnit(singleUnit(tasks, LocoutJobTaskItem::getQtyUnit));
        job.setPieceUnit(singleUnit(tasks, LocoutJobTaskItem::getPieceUnit));
        job.setVolumeUnit(singleUnit(tasks, LocoutJobTaskItem::getVolumeUnit));
        job.setWeightUnit(singleUnit(tasks, LocoutJobTaskItem::getWeightUnit));
        job.setTotalQty(job.getQtyUnit() == null ? null : sum(tasks, LocoutJobTaskItem::getTaskQty));
        job.setTotalPiece(job.getPieceUnit() == null ? null : sum(tasks, LocoutJobTaskItem::getTaskPiece));
        job.setTotalVolume(job.getVolumeUnit() == null ? null : sum(tasks, LocoutJobTaskItem::getTaskVolume));
        job.setTotalGrossWeight(job.getWeightUnit() == null ? null : sum(tasks, LocoutJobTaskItem::getTaskGrossWeight));
        job.setTotalNetWeight(job.getWeightUnit() == null ? null : sum(tasks, LocoutJobTaskItem::getTaskNetWeight));
    }

    private static String singleUnit(List<LocoutJobTaskItem> tasks, Function<LocoutJobTaskItem, String> getter) {
        var units = tasks.stream().map(getter).filter(Objects::nonNull).distinct().toList();
        return units.size() == 1 ? units.getFirst() : null;
    }

    static <T> BigDecimal sum(List<T> items, Function<T, BigDecimal> field) {
        return items.stream().map(field).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
