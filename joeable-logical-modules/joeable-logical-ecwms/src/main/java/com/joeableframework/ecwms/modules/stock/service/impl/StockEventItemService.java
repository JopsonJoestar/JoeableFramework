package com.joeableframework.ecwms.modules.stock.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.datascope.annotation.DataScope;
import com.joeableframework.ecwms.modules.analysis.domain.AnalysisScope;
import com.joeableframework.ecwms.modules.analysis.domain.AnalysisView;
import com.joeableframework.ecwms.modules.analysis.domain.dto.param.AnalysisQuery;
import com.joeableframework.ecwms.modules.analysis.domain.dto.result.AnalysisRow;
import com.joeableframework.ecwms.modules.stock.domain.StockReport;
import com.joeableframework.ecwms.modules.stock.domain.StockReportScope;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockPageQuery;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockReportQuery;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockChargeActivity;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockReportRow;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockRow;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockEventItem;
import com.joeableframework.ecwms.modules.stock.mapper.StockEventItemMapper;
import com.joeableframework.ecwms.modules.stock.service.IStockEventItemService;
import com.joeableframework.mybatisplus.service.BaseService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class StockEventItemService extends BaseService<StockEventItemMapper, StockEventItem> implements IStockEventItemService {

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<StockRow> listEvents(StockPageQuery query) {
        var page = getBaseMapper().selectEvents(Page.of(query.getPage(), query.getPageSize()), query);
        return new PageResult<>(page.getRecords(), page.getTotal());
    }

    @Override
    @DataScope(selfWithinOrg = true)
    public List<StockChargeActivity> listChargeActivities(String warehouseId, String entrusterId) {
        return getBaseMapper().selectChargeActivities(warehouseId, entrusterId);
    }

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<StockReportRow> listReport(StockReportQuery query, StockReportScope scope) {
        boolean grouped = scope.getView() == StockReport.View.TOTALS || scope.getView() == StockReport.View.DISTRIBUTION;
        Page<StockReportRow> page = grouped ? null : Page.of(query.getPage(), query.getPageSize());
        if (page != null) {
            page.setOptimizeCountSql(false);
        }
        var rows = getBaseMapper().selectReport(page, query, scope);
        return new PageResult<>(rows, page == null ? rows.size() : page.getTotal());
    }

    @Override
    public PageResult<AnalysisRow> listOperations(AnalysisQuery query, AnalysisScope scope) {
        Page<AnalysisRow> page = scope.getView() == AnalysisView.OPERATION_PAGE
                ? Page.of(query.getPage(), query.getPageSize()) : null;
        if (page != null) {
            page.setOptimizeCountSql(false);
        }
        var rows = getBaseMapper().selectOperations(page, query, scope);
        return new PageResult<>(rows, page == null ? rows.size() : page.getTotal());
    }

    @Override
    public PageResult<AnalysisRow> listTurnover(AnalysisQuery query, AnalysisScope scope) {
        Page<AnalysisRow> page = Page.of(query.getPage(), query.getPageSize());
        // 周转涉及窗口聚合，正常分页复用同一条查询给出的总行数。
        page.setSearchCount(false);
        var rows = getBaseMapper().selectTurnover(page, query, scope);
        if (rows.isEmpty() && query.getPage() > 1) {
            var first = getBaseMapper().selectTurnover(Page.of(1, 1, false), query, scope);
            return new PageResult<>(rows, first.isEmpty() ? 0L : first.getFirst().getMatchingRows());
        }
        return new PageResult<>(rows, rows.isEmpty() ? 0L : rows.getFirst().getMatchingRows());
    }

    @Override
    public PageResult<AnalysisRow> listMovement(AnalysisQuery query, AnalysisScope scope) {
        var rows = getBaseMapper().selectMovement(null, query, scope);
        return new PageResult<>(rows, (long) rows.size());
    }
}
