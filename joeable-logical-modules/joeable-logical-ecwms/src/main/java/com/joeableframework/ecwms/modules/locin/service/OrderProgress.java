package com.joeableframework.ecwms.modules.locin.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocinStatusEnum;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobTaskItem;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinOrderItem;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 订单额度由已审核作业的有效任务逐行核算，短收不返还，超收仅抵扣未下达量。 */
@Service
@RequiredArgsConstructor
public class OrderProgress {

    private final ILocinOrderService locinOrderService;
    private final ILocinOrderItemService locinOrderItemService;
    private final ILocinJobTaskItemService locinJobTaskItemService;

    public Map<String, List<LocinJobTaskItem>> activeTasks(Collection<String> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return locinJobTaskItemService.list(Wrappers.<LocinJobTaskItem>lambdaQuery()
                        .in(LocinJobTaskItem::getLocinOrderItemId, ids)
                        .notIn(LocinJobTaskItem::getLocinStatus, LocinStatusEnum.DRAFT, LocinStatusEnum.VOID))
                .stream().collect(Collectors.groupingBy(LocinJobTaskItem::getLocinOrderItemId));
    }

    public static BigDecimal available(LocinOrderItem item, List<LocinJobTaskItem> tasks) {
        var committed = sum(tasks, task -> task.getTaskQty().max(task.getActQty()));
        return item.getOrderQty().subtract(committed).max(BigDecimal.ZERO);
    }

    public static BigDecimal sum(List<LocinJobTaskItem> tasks, Function<LocinJobTaskItem, BigDecimal> getter) {
        return tasks.stream().map(getter).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** 调用方已在当前事务中按仓库、订单顺序加锁。 */
    public void refresh(String locinOrderId) {
        if (locinOrderId == null) {
            return;
        }
        var order = locinOrderService.getOptById(locinOrderId)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "入库订单不存在"));
        var items = locinOrderItemService.list(Wrappers.<LocinOrderItem>lambdaQuery()
                .eq(LocinOrderItem::getLocinOrderId, locinOrderId));
        var active = activeTasks(items.stream().map(LocinOrderItem::getLocinOrderItemId).toList());
        boolean hasRemaining = false;
        for (var item : items) {
            var tasks = active.getOrDefault(item.getLocinOrderItemId(), List.of());
            hasRemaining |= available(item, tasks).signum() > 0;
            item.setTaskQty(sum(tasks, LocinJobTaskItem::getTaskQty));
            item.setTaskPiece(sum(tasks, LocinJobTaskItem::getTaskPiece));
            item.setTaskVolume(sum(tasks, LocinJobTaskItem::getTaskVolume));
            item.setTaskGrossWeight(sum(tasks, LocinJobTaskItem::getTaskGrossWeight));
            item.setTaskNetWeight(sum(tasks, LocinJobTaskItem::getTaskNetWeight));
            if (!locinOrderItemService.updateById(item)) {
                throw new BusinessException(ResultCode.VERSION_CONFLICT);
            }
        }
        order.setLocinStatus(active.isEmpty() ? LocinStatusEnum.AUDITED
                : hasRemaining ? LocinStatusEnum.ASSIGNING : LocinStatusEnum.ASSIGNED);
        if (!locinOrderService.updateById(order)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
    }
}
