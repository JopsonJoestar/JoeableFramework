package com.joeableframework.ecwms.modules.cost.engine;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.CostDirectionEnum;
import com.joeableframework.ecwms.common.enums.CostStatusEnum;
import com.joeableframework.ecwms.common.enums.CostTypeEnum;
import com.joeableframework.ecwms.modules.cost.domain.entity.Cost;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostItem;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** 金额按单张费用单归集，保持原收支方向和冲减符号。 */
public final class CostProgress {

    private CostProgress() {
    }

    public static void total(Cost bill, List<CostItem> items) {
        BigDecimal sum = BigDecimal.ZERO;
        for (var item : items) {
            if (item.getCancelTime() != null) {
                continue;
            }
            if (item.getIeTag() != bill.getIeTag() || !bill.getCurrencyCode().equals(item.getCurrencyCode())) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "同一费用单的币别及收支方向必须一致");
            }
            checkAmount(item.getAmount());
            sum = sum.add(item.getAmount().setScale(bill.getDecimalPlaces(), RoundingMode.UNNECESSARY));
        }
        checkAmount(sum);
        bill.setIncomeAmount(bill.getIeTag() == CostDirectionEnum.INCOME ? sum : BigDecimal.ZERO);
        bill.setExpenseAmount(bill.getIeTag() == CostDirectionEnum.EXPENSE ? sum : BigDecimal.ZERO);
        bill.setAdjustAmount(bill.getCostType() == CostTypeEnum.ADJUSTMENT ? sum : BigDecimal.ZERO);
    }

    public static void checkAmount(BigDecimal amount) {
        if (amount.precision() - amount.scale() > 14) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "费用金额超出可存储范围，请核对计费依据");
        }
    }

    public static void advance(Cost bill, CostStatusEnum next) {
        var current = bill.getCostStatus();
        boolean allowed = switch (next) {
            case VOID, AUDITED -> current == CostStatusEnum.DRAFT;
            case PENDING -> current == CostStatusEnum.AUDITED || current == CostStatusEnum.DISPUTED;
            case DISPUTED, CONFIRMED -> current == CostStatusEnum.PENDING;
            case DRAFT -> false;
        };
        if (!allowed) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "费用单状态已变更，请刷新");
        }
        bill.setCostStatus(next);
    }
}
