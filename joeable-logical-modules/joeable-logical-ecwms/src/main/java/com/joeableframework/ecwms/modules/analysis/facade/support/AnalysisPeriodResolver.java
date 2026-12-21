package com.joeableframework.ecwms.modules.analysis.facade.support;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.analysis.domain.AnalysisScope;
import com.joeableframework.ecwms.modules.analysis.domain.AnalysisView;
import com.joeableframework.ecwms.modules.analysis.domain.dto.param.AnalysisQuery.Period;
import com.joeableframework.ecwms.modules.analysis.domain.dto.param.AnalysisQuery;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockReportQuery.Metric;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;

public final class AnalysisPeriodResolver {
    private AnalysisPeriodResolver() {
    }

    public static AnalysisScope resolve(AnalysisView view, AnalysisQuery query, ZoneId zone, Instant cutoff,
                                        boolean inbound, boolean outbound) {
        var today = cutoff.atZone(zone).toLocalDate();
        boolean cost = switch (view) {
            case COST_PAGE, COST_TREND, COST_OVERVIEW -> true;
            default -> false;
        };
        var period = query.getPeriod();
        if (view == AnalysisView.WORKSPACE_TREND && period == null) {
            period = Period.WEEK;
        }
        var start = query.getStartDate();
        var end = query.getEndDate();
        if (cost && start != null && end != null) {
            start = start.withDayOfMonth(1);
            end = end.withDayOfMonth(end.lengthOfMonth());
            if (end.getYear() == today.getYear() && end.getMonth() == today.getMonth()) {
                end = today;
            }
        }
        if (start == null && end == null && period != Period.CUSTOM) {
            end = today;
            if (view == AnalysisView.STOCK_TURNOVER && period == null) {
                end = today.minusDays(1);
                period = Period.RECENT;
            }
            if (period == Period.YESTERDAY) {
                end = today.minusDays(1);
            } else if (period == Period.PREVIOUS) {
                end = today.withDayOfMonth(1).minusDays(1);
            }
            start = switch (period == null ? Period.MONTH : period) {
                case TODAY, YESTERDAY -> end;
                case WEEK -> end.minusDays(6);
                case RECENT -> end.minusDays(29);
                default -> cost ? end.withDayOfMonth(1).minusMonths(5) : end.withDayOfMonth(1);
            };
        }
        if (view == AnalysisView.WORKSPACE_OVERVIEW || view == AnalysisView.STOCK_AGING
                || view == AnalysisView.STOCK_EXPIRY || view == AnalysisView.WORKSPACE_ALERTS) {
            start = today;
            end = today;
        }
        if (start == null || end == null || start.getYear() < 1000 || end.isBefore(start) || end.isAfter(today)
                || query.getMinDays() != null && query.getMaxDays() != null && query.getMinDays().compareTo(query.getMaxDays()) > 0) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请检查业务日期或周转天数范围");
        }
        return new AnalysisScope(view, zone.getId(), ZoneId.systemDefault().getId(),
                LocalDateTime.ofInstant(cutoff, ZoneId.systemDefault()), today, start, end,
                view == AnalysisView.OPERATION_OVERVIEW ? previousStart(start, end) : null,
                query.getMetric() == null ? Metric.QUANTITY : query.getMetric(), List.of(30, 60, 90, 180, 365),
                inbound, outbound);
    }

    private static LocalDate previousStart(LocalDate start, LocalDate end) {
        boolean wholeMonth = start.getDayOfMonth() == 1 && start.plusMonths(1).equals(end.plusDays(1));
        return wholeMonth ? start.minusMonths(1) : start.minusDays(ChronoUnit.DAYS.between(start, end) + 1);
    }
}
