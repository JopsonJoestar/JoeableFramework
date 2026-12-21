package com.joeableframework.ecwms.modules.locin.facade.impl;

import com.joeableframework.ecwms.modules.stock.service.StockMeasure;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocinStatusEnum;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobActItem;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobPlanItem;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobTaskItem;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobActItemService;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobPlanItemService;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobTaskItemService;
import com.joeableframework.ecwms.modules.locin.service.InboundPosting;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/** 上架和反向冲销共用同一条累计链，使用实际过账计量值而非重新换算。 */
@Component
@RequiredArgsConstructor
class PutProgress {

    private final ILocinJobPlanItemService locinJobPlanItemService;
    private final ILocinJobActItemService locinJobActItemService;
    private final ILocinJobTaskItemService locinJobTaskItemService;
    private final InboundPosting inboundPosting;

    void updatePlanned(LocinJobActItem act, StockMeasure amount, boolean reverse) {
        act.setPlanQty(change(act.getPlanQty(), amount.getQty(), reverse));
        act.setPlanPiece(change(act.getPlanPiece(), amount.getPiece(), reverse));
        act.setPlanVolume(change(act.getPlanVolume(), amount.getVolume(), reverse));
        act.setPlanGrossWeight(change(act.getPlanGrossWeight(), amount.getGross(), reverse));
        act.setPlanNetWeight(change(act.getPlanNetWeight(), amount.getNet(), reverse));
        act.setPlanArea(change(act.getPlanArea(), amount.getArea(), reverse));
        if (!locinJobActItemService.updateById(act)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
    }

    static void accumulate(LocinJobPlanItem plan, StockMeasure amount, boolean reverse) {
        plan.setPutQty(change(plan.getPutQty(), amount.getQty(), reverse));
        plan.setPutPiece(change(plan.getPutPiece(), amount.getPiece(), reverse));
        plan.setPutVolume(change(plan.getPutVolume(), amount.getVolume(), reverse));
        plan.setPutGrossWeight(change(plan.getPutGrossWeight(), amount.getGross(), reverse));
        plan.setPutNetWeight(change(plan.getPutNetWeight(), amount.getNet(), reverse));
        plan.setPutArea(change(plan.getPutArea(), amount.getArea(), reverse));
        if (plan.getPutQty().compareTo(plan.getPlanQty()) > 0) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "累计上架数量超过原计划");
        }
        if (plan.getLocinStatus() != LocinStatusEnum.VOID) {
            if (plan.getPutQty().compareTo(plan.getPlanQty()) == 0) {
                plan.setLocinStatus(LocinStatusEnum.STORED);
            } else {
                plan.setLocinStatus(plan.getPutQty().signum() > 0 ? LocinStatusEnum.STORING : LocinStatusEnum.ASSIGNED);
            }
        }
    }

    void apply(LocinJobActItem act, LocinJobPlanItem plan, StockMeasure amount, boolean reverse) {
        if (plan != null) {
            accumulate(plan, amount, reverse);
            if (!locinJobPlanItemService.updateById(plan)) {
                throw new BusinessException(ResultCode.VERSION_CONFLICT);
            }
            // 已经取消剩余部分的计划保持取消，反向冲销也不重新占用容量。
            if (reverse && plan.getLocinStatus() == LocinStatusEnum.VOID) {
                updatePlanned(act, amount, true);
            }
        }
        act.setPutQty(change(act.getPutQty(), amount.getQty(), reverse));
        act.setPutPiece(change(act.getPutPiece(), amount.getPiece(), reverse));
        act.setPutVolume(change(act.getPutVolume(), amount.getVolume(), reverse));
        act.setPutGrossWeight(change(act.getPutGrossWeight(), amount.getGross(), reverse));
        act.setPutNetWeight(change(act.getPutNetWeight(), amount.getNet(), reverse));
        act.setPutArea(change(act.getPutArea(), amount.getArea(), reverse));
        if (act.getPutQty().compareTo(act.getActQty()) == 0) {
            act.setLocinStatus(LocinStatusEnum.STORED);
        } else {
            act.setLocinStatus(act.getPutQty().signum() == 0 ? LocinStatusEnum.RECEIVED : LocinStatusEnum.STORING);
        }
        if (!locinJobActItemService.updateById(act)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
    }

    void refresh(PutWork.Context context, Set<String> affectedTaskIds) {
        var remaining = new HashSet<>(affectedTaskIds);
        for (var task : locinJobTaskItemService.list(Wrappers.<LocinJobTaskItem>lambdaQuery()
                .eq(LocinJobTaskItem::getLocinJobId, context.getJob().getLocinJobId())
                .in(LocinJobTaskItem::getLocinJobTaskItemId, affectedTaskIds))) {
            remaining.remove(task.getLocinJobTaskItemId());
            var rows = context.getActs().values().stream().filter(a -> a.getLocinStatus() != LocinStatusEnum.VOID
                    && task.getLocinJobTaskItemId().equals(a.getLocinJobTaskItemId())).toList();
            task.setPutQty(rows.stream().map(LocinJobActItem::getPutQty).filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
            task.setPutPiece(rows.stream().map(LocinJobActItem::getPutPiece).filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
            task.setPutVolume(rows.stream().map(LocinJobActItem::getPutVolume).filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
            task.setPutGrossWeight(rows.stream().map(LocinJobActItem::getPutGrossWeight).filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
            task.setPutNetWeight(rows.stream().map(LocinJobActItem::getPutNetWeight).filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
            task.setLocinStatus(InboundPosting.taskStatus(task));
            if (!locinJobTaskItemService.updateById(task)) {
                throw new BusinessException(ResultCode.VERSION_CONFLICT);
            }
        }
        if (!remaining.isEmpty()) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE);
        }
        inboundPosting.refresh(context.getJob());
    }

    private static BigDecimal change(BigDecimal current, BigDecimal delta, boolean reverse) {
        if (delta == null) {
            return current;
        }
        BigDecimal result = Objects.requireNonNullElse(current, BigDecimal.ZERO).add(reverse ? delta.negate() : delta);
        if (result.signum() < 0) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "累计进度不能为负数");
        }
        return result;
    }
}
