package com.joeableframework.ecwms.modules.analysis.facade.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.analysis.domain.AnalysisScope;
import com.joeableframework.ecwms.modules.analysis.domain.AnalysisView;
import com.joeableframework.ecwms.modules.analysis.domain.dto.param.AnalysisQuery;
import com.joeableframework.ecwms.modules.analysis.domain.dto.result.AnalysisResult;
import com.joeableframework.ecwms.modules.analysis.domain.dto.result.AnalysisRow;
import com.joeableframework.ecwms.modules.analysis.facade.IAnalysisFacade;
import com.joeableframework.ecwms.modules.analysis.service.AnalysisPeriod;
import com.joeableframework.ecwms.modules.analysis.service.WorkspacePending;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Unit;
import com.joeableframework.ecwms.modules.basedata.service.BaseAccess;
import com.joeableframework.ecwms.modules.basedata.service.IUnitService;
import com.joeableframework.ecwms.modules.basedata.service.IWareBinService;
import com.joeableframework.ecwms.modules.cost.service.ICostService;
import com.joeableframework.ecwms.modules.locner.facade.impl.CountGuard;
import com.joeableframework.ecwms.modules.stock.service.IStockEventItemService;
import com.joeableframework.ecwms.modules.stock.service.IStockItemService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AnalysisFacade implements IAnalysisFacade {
    private final BaseAccess access;
    private final CountGuard countGuard;
    private final WorkspacePending pending;
    private final IStockEventItemService events;
    private final IStockItemService stock;
    private final IWareBinService bins;
    private final ICostService costs;
    private final IUnitService units;

    @Override
    @Transactional(readOnly = true)
    public R<AnalysisResult> doQuery(AnalysisView view, AnalysisQuery query) {
        var warehouse = access.requireWarehouse(query.getWarehouseId());
        var now = Instant.now();
        var cutoff = query.getCutoff() == null ? now : Instant.ofEpochMilli(query.getCutoff());
        if (cutoff.isAfter(now)) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "统计截止时间不能晚于当前时间");
        }
        boolean workspace = view.name().startsWith("WORKSPACE_");
        boolean blind = !view.name().startsWith("COST_") && countGuard.isBlind(warehouse.getWarehouseId());
        var scope = AnalysisPeriod.resolve(view, query, ZoneId.of(warehouse.getTimeZone()), cutoff,
                !workspace || access.hasPermission("Ecwms:Stock:Inbound:Totals"),
                !workspace || access.hasPermission("Ecwms:Stock:Outbound:Totals"));
        Map<String, Long> stages = Map.of();
        if (view == AnalysisView.WORKSPACE_PENDING || view == AnalysisView.WORKSPACE_ALERTS) {
            stages = pending.list(query.getWarehouseId(), blind, view == AnalysisView.WORKSPACE_ALERTS);
        }
        PageResult<AnalysisRow> rows = blind ? new PageResult<>(List.of(), 0L) : load(query, scope);
        if (!view.name().startsWith("COST_")) {
            fillUnits(rows.getItems());
        }
        return R.ok(new AnalysisResult(query.getWarehouseId(), warehouse.getWarehouseName(), scope.getTimeZone(),
                cutoff.toEpochMilli(), scope.getToday(), scope.getStartDate(), scope.getEndDate(), blind, stages,
                rows.getItems(), rows.getTotal()));
    }

    private void fillUnits(List<AnalysisRow> rows) {
        var codes = rows.stream().map(AnalysisRow::getUnit).filter(Objects::nonNull).collect(Collectors.toSet());
        if (codes.isEmpty()) {
            return;
        }
        var labels = units.list(Wrappers.<Unit>lambdaQuery().in(Unit::getUnitCode, codes))
                .stream().collect(Collectors.toMap(Unit::getUnitCode, unit -> unit));
        for (var row : rows) {
            var unit = labels.get(row.getUnit());
            if (unit != null) {
                row.setUnitName(unit.getUnitName());
                row.setUnitNameEn(unit.getUnitNameEn());
            }
        }
    }

    private PageResult<AnalysisRow> load(AnalysisQuery query, AnalysisScope scope) {
        return switch (scope.getView()) {
            case WORKSPACE_PENDING -> new PageResult<>(List.of(), 0L);
            case WORKSPACE_ALERTS -> {
                query.setGroup(AnalysisQuery.Group.STATUS);
                yield access.hasPermission("Ecwms:Stock:Expiry:Totals") ? stock.listRisk(query, scope)
                        : new PageResult<>(List.of(), 0L);
            }
            case WORKSPACE_OVERVIEW -> workspace(query, scope);
            case WORKSPACE_TREND -> scope.getInbound() || scope.getOutbound()
                    ? events.listOperations(query, scope) : new PageResult<>(List.of(), 0L);
            case OPERATION_OVERVIEW, OPERATION_TREND, OPERATION_PAGE -> events.listOperations(query, scope);
            case STOCK_OVERVIEW -> stock.listInventory(query, scope);
            case STOCK_TREND -> events.listMovement(query, scope);
            case STOCK_TURNOVER -> events.listTurnover(query, scope);
            case STOCK_AGING, STOCK_EXPIRY -> stock.listRisk(query, scope);
            case BIN_OVERVIEW, BIN_PAGE, BIN_DETAILS -> bins.listUtilization(query, scope);
            case COST_OVERVIEW, COST_TREND, COST_PAGE -> costs.listRevenue(query, scope);
        };
    }

    private PageResult<AnalysisRow> workspace(AnalysisQuery query, AnalysisScope scope) {
        List<AnalysisRow> rows = new ArrayList<>();
        if (scope.getInbound() || scope.getOutbound()) {
            rows.addAll(events.listOperations(query, scope).getItems());
        }
        if (access.hasPermission("Ecwms:Stock:Item:Totals")) {
            rows.addAll(stock.listInventory(query, scope).getItems());
            if (access.hasPermission("Ecwms:BaseData:WareBin:Page") || access.hasPermission("Ecwms:Analysis:Bin:Overview")) {
                rows.addAll(bins.listUtilization(query, scope).getItems());
            }
        }
        return new PageResult<>(rows, (long) rows.size());
    }
}
