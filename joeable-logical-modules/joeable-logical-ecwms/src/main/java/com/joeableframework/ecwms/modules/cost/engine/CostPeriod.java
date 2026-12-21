package com.joeableframework.ecwms.modules.cost.engine;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostContract;

import java.time.LocalDate;
import java.time.YearMonth;

/** 仓库当地自然日，含首日、不含结束日。每个月独立取约定日，避免二月截短导致后续漂移。 */
public record CostPeriod(LocalDate start, LocalDate end) {

    public static CostPeriod of(CostContract contract, LocalDate date) {
        int day = contract.getSettlementDay();
        var effective = contract.getEffectiveStartTime().toLocalDate();
        var expiry = contract.getEffectiveEndTime() == null ? LocalDate.MAX : contract.getEffectiveEndTime().toLocalDate();
        if (date.isBefore(effective) || !date.isBefore(expiry) || day < 1 || day > 31) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "所选日期不在合同生效期内或结算起始日无效");
        }
        var month = YearMonth.from(date);
        if (boundary(month, day).isAfter(date)) {
            month = month.minusMonths(1);
        }
        var first = boundary(month, day);
        var next = boundary(month.plusMonths(1), day);
        return new CostPeriod(first.isBefore(effective) ? effective : first, next.isAfter(expiry) ? expiry : next);
    }

    private static LocalDate boundary(YearMonth month, int day) {
        return month.atDay(Math.min(day, month.lengthOfMonth()));
    }

    public boolean contains(LocalDate date) {
        return !date.isBefore(start) && date.isBefore(end);
    }
}
