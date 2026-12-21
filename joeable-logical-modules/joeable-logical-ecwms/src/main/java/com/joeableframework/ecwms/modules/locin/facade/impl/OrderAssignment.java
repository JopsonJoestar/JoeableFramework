package com.joeableframework.ecwms.modules.locin.facade.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocinStatusEnum;
import com.joeableframework.ecwms.modules.basedata.service.BaseAccess;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJob;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobTaskItem;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinOrder;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinOrderItem;
import com.joeableframework.ecwms.modules.locin.service.ILocinOrderItemService;
import com.joeableframework.ecwms.modules.locin.service.ILocinOrderService;
import com.joeableframework.ecwms.modules.locin.service.OrderProgress;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
class OrderAssignment {

    private final BaseAccess access;
    private final ILocinOrderService locinOrderService;
    private final ILocinOrderItemService locinOrderItemService;
    private final OrderProgress progress;

    LocinOrder lock(String orderId) {
        if (orderId == null) {
            return null;
        }
        var order = locinOrderService.getByIdForUpdate(orderId).orElseThrow(InboundChecks::missing);
        access.requireVisible(order.getSysOrgCode(), order.getCreateId());
        return order;
    }

    /** 同一订单行可拆成不同托盘任务，保存或审核时按行汇总后与最新额度比较。 */
    void check(LocinOrder order, LocinJob job, List<LocinJobTaskItem> tasks) {
        if (order == null) {
            if (tasks.stream().anyMatch(task -> task.getLocinOrderItemId() != null)) {
                throw new BusinessException(ResultCode.INVALID_REFERENCE, "直接作业不能引用订单明细");
            }
            return;
        }
        if (order.getLocinStatus() != LocinStatusEnum.AUDITED && order.getLocinStatus() != LocinStatusEnum.ASSIGNING) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "订单未审核或已无可下达数量");
        }
        if (!order.getWarehouseId().equals(job.getWarehouseId())
                || !order.getEntrusterId().equals(job.getEntrusterId())
                || !Objects.equals(order.getBonded(), job.getBonded()) || order.getLocinType() != job.getLocinType()) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE, "作业仓库、委托人、保税属性及类型必须与订单一致");
        }
        job.setLocinOrderNo(order.getLocinOrderNo());
        var items = locinOrderItemService.list(Wrappers.<LocinOrderItem>lambdaQuery()
                        .eq(LocinOrderItem::getLocinOrderId, order.getLocinOrderId())).stream()
                .collect(Collectors.toMap(LocinOrderItem::getLocinOrderItemId, Function.identity()));
        var requested = new HashMap<String, BigDecimal>();
        for (var task : tasks) {
            var item = items.get(task.getLocinOrderItemId());
            if (item == null || !item.getShipperId().equals(task.getShipperId())
                    || !item.getSkuId().equals(task.getSkuId()) || !item.getQtyUnit().equals(task.getQtyUnit())) {
                throw new BusinessException(ResultCode.INVALID_REFERENCE, "订单明细、商品、货主或数量单位不匹配");
            }
            requested.merge(item.getLocinOrderItemId(), task.getTaskQty(), BigDecimal::add);
        }
        var active = progress.activeTasks(requested.keySet());
        requested.forEach((id, qty) -> {
            var item = items.get(id);
            if (qty.compareTo(OrderProgress.available(item, active.getOrDefault(id, List.of()))) > 0) {
                throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "订单第" + item.getLineNo() + "行已超出可下达数量");
            }
        });
    }
}
