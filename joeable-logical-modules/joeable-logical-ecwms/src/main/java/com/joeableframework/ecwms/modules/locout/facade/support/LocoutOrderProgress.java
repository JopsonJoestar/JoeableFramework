package com.joeableframework.ecwms.modules.locout.facade.support;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocoutOrderStatusEnum;
import com.joeableframework.ecwms.common.enums.LocoutStatusEnum;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobTaskItem;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutOrderItem;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobTaskItemService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutOrderItemService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

/** 只统计有效已审核任务的下达额度。实装进度不参与订单状态计算。 */
@Component
@RequiredArgsConstructor
public class LocoutOrderProgress {

    private final ILocoutOrderService locoutOrderService;
    private final ILocoutOrderItemService locoutOrderItemService;
    private final ILocoutJobTaskItemService locoutJobTaskItemService;

    public void refresh(String locoutOrderId) {
        if (locoutOrderId == null) {
            return;
        }
        var order = locoutOrderService.getOptById(locoutOrderId)
                .orElseThrow(() -> new BusinessException(ResultCode.INVALID_REFERENCE, "订单不存在"));
        var items = locoutOrderItemService.list(Wrappers.<LocoutOrderItem>lambdaQuery()
                .eq(LocoutOrderItem::getLocoutOrderId, locoutOrderId));
        if (items.isEmpty() || order.getLocoutStatus() == LocoutOrderStatusEnum.DRAFT
                || order.getLocoutStatus() == LocoutOrderStatusEnum.VOID) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "订单未审核、无有效明细或已作废");
        }
        var tasks = locoutJobTaskItemService.list(Wrappers.<LocoutJobTaskItem>lambdaQuery()
                        .in(LocoutJobTaskItem::getLocoutOrderItemId, items.stream().map(LocoutOrderItem::getLocoutOrderItemId).toList())
                        .notIn(LocoutJobTaskItem::getLocoutStatus, LocoutStatusEnum.DRAFT, LocoutStatusEnum.VOID))
                .stream().collect(Collectors.groupingBy(LocoutJobTaskItem::getLocoutOrderItemId));
        for (var item : items) {
            var lines = tasks.getOrDefault(item.getLocoutOrderItemId(), List.of());
            item.setTaskQty(LocoutTaskProgress.sum(lines, LocoutJobTaskItem::getTaskQty));
            item.setTaskPiece(LocoutTaskProgress.sum(lines, LocoutJobTaskItem::getTaskPiece));
            item.setTaskVolume(LocoutTaskProgress.sum(lines, LocoutJobTaskItem::getTaskVolume));
            item.setTaskNetWeight(LocoutTaskProgress.sum(lines, LocoutJobTaskItem::getTaskNetWeight));
            item.setTaskGrossWeight(LocoutTaskProgress.sum(lines, LocoutJobTaskItem::getTaskGrossWeight));
            item.setLocoutStatus(lineStatus(item.getOrderQty(), item.getTaskQty()));
            if (!locoutOrderItemService.updateById(item)) {
                throw new BusinessException(ResultCode.VERSION_CONFLICT);
            }
        }
        order.setLocoutStatus(status(items));
        if (!locoutOrderService.updateById(order)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
    }

    static LocoutOrderStatusEnum lineStatus(BigDecimal ordered, BigDecimal assigned) {
        if (assigned.signum() < 0 || assigned.compareTo(ordered) > 0) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "任务累计下达量超出订单明细");
        }
        if (assigned.signum() == 0) {
            return LocoutOrderStatusEnum.AUDITED;
        }
        return assigned.compareTo(ordered) == 0 ? LocoutOrderStatusEnum.ASSIGNED : LocoutOrderStatusEnum.ASSIGNING;
    }

    static LocoutOrderStatusEnum status(List<LocoutOrderItem> items) {
        if (items.stream().allMatch(item -> item.getLocoutStatus() == LocoutOrderStatusEnum.AUDITED)) {
            return LocoutOrderStatusEnum.AUDITED;
        }
        return items.stream().allMatch(item -> item.getLocoutStatus() == LocoutOrderStatusEnum.ASSIGNED)
                ? LocoutOrderStatusEnum.ASSIGNED : LocoutOrderStatusEnum.ASSIGNING;
    }
}
