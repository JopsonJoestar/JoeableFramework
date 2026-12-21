package com.joeableframework.ecwms.modules.stock.facade.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.directory.AuditNameResolver;
import com.joeableframework.ecwms.modules.locner.guard.LocnerCountGuard;
import com.joeableframework.ecwms.modules.stock.domain.StockReport.View;
import com.joeableframework.ecwms.modules.stock.domain.StockReport;
import com.joeableframework.ecwms.modules.stock.domain.StockReportScope;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockReportQuery;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockReportResult;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockEvent;
import com.joeableframework.ecwms.modules.stock.facade.IStockReportFacade;
import com.joeableframework.ecwms.modules.stock.service.IStockEventItemService;
import com.joeableframework.ecwms.modules.stock.service.IStockEventService;
import com.joeableframework.ecwms.modules.stock.service.IStockItemService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StockReportFacade implements IStockReportFacade {
    private final DataAccessScope dataAccessScope;
    private final AuditNameResolver auditNameResolver;
    private final LocnerCountGuard locnerCountGuard;
    private final IStockEventService stockEventService;
    private final IStockEventItemService stockEventItemService;
    private final IStockItemService stockItemService;

    @Override
    public R<StockReportResult> doPageGrid(StockReport report, StockReportQuery query) {
        return read(report, View.SUMMARY, query);
    }

    @Override
    public R<StockReportResult> doDetails(StockReport report, StockReportQuery query) {
        return read(report, View.DETAILS, query);
    }

    @Override
    public R<StockReportResult> doTotals(StockReport report, StockReportQuery query) {
        return read(report, View.TOTALS, query);
    }

    @Override
    public R<StockReportResult> doDistribution(StockReportQuery query) {
        return read(StockReport.AGING, View.DISTRIBUTION, query);
    }

    private R<StockReportResult> read(StockReport report, View view, StockReportQuery query) {
        var now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        var warehouse = dataAccessScope.visibleWarehouse(query.getWarehouseId());
        locnerCountGuard.checkRead(warehouse.getWarehouseId());
        var cutoff = query.getCutoff() == null ? now : Instant.ofEpochMilli(query.getCutoff());
        if (cutoff.isAfter(now)) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "查询截止时间不能晚于当前时间");
        }
        var scope = scope(report, view, query, ZoneId.of(warehouse.getTimeZone()), cutoff);
        // 翻页间有新的过账时按首次查询的截止时间重放，避免当前余额串入旧结果。
        boolean live = scope.getCurrent() && !stockEventService.exists(Wrappers.<StockEvent>lambdaQuery()
                .eq(StockEvent::getWarehouseId, warehouse.getWarehouseId())
                .gt(StockEvent::getEventTime, scope.getCutoff()));
        var result = live ? stockItemService.listReport(query, scope) : stockEventItemService.listReport(query, scope);
        if (view == View.DETAILS) {
            auditNameResolver.fillAudit(result.getItems());
        }
        return R.ok(new StockReportResult(result.getItems(), result.getTotal(), cutoff.toEpochMilli(),
                scope.getTimeZone(), scope.getStartDate(), scope.getEndDate(), scope.getToday()));
    }

    static StockReportScope scope(StockReport report, View view, StockReportQuery query, ZoneId zone, Instant cutoff) {
        var system = ZoneId.systemDefault();
        var today = cutoff.atZone(zone).toLocalDate();
        var until = query.getEndDate();
        if (report == StockReport.EXPIRY || until == null) {
            until = report == StockReport.SNAPSHOT ? today.minusDays(1) : today;
        }
        boolean period = report == StockReport.INBOUND || report == StockReport.OUTBOUND || report == StockReport.BALANCE;
        LocalDate start = period ? query.getStartDate() : until;
        if (start == null) {
            start = until.withDayOfMonth(1);
        }
        if (start.isAfter(until) || until.isAfter(today) || start.getYear() < 1000) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请选择有效的仓库业务日期范围");
        }
        var limits = query.getLimits() == null ? List.of(30, 60, 90, 180, 365) : List.copyOf(query.getLimits());
        for (int i = 1; i < limits.size(); i++) {
            if (limits.get(i) <= limits.get(i - 1)) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "库龄分界必须严格递增");
            }
        }
        if (query.getAdjustment() != null && (report != StockReport.BALANCE || view != View.DETAILS)) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "仅收发存明细可追溯盘点变动");
        }
        var metric = query.getMetric() == null ? StockReportQuery.Metric.QUANTITY : query.getMetric();
        var next = until.plusDays(1);
        return new StockReportScope(report, view, zone.getId(), system.getId(), LocalDateTime.ofInstant(cutoff, system),
                today, start, until, start.atStartOfDay(zone).withZoneSameInstant(system).toLocalDateTime(),
                next.atStartOfDay(zone).withZoneSameInstant(system).toLocalDateTime(), start.atStartOfDay(),
                next.atStartOfDay(), limits, metric, until.equals(today) && (report == StockReport.AGING || report == StockReport.EXPIRY));
    }
}
