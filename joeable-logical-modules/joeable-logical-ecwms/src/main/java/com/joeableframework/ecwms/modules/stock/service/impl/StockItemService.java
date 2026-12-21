package com.joeableframework.ecwms.modules.stock.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.datascope.annotation.DataScope;
import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import com.joeableframework.ecwms.common.enums.StockStageEnum;
import com.joeableframework.ecwms.modules.analysis.domain.AnalysisScope;
import com.joeableframework.ecwms.modules.analysis.domain.AnalysisView;
import com.joeableframework.ecwms.modules.analysis.domain.dto.param.AnalysisQuery;
import com.joeableframework.ecwms.modules.analysis.domain.dto.result.AnalysisRow;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerCount;
import com.joeableframework.ecwms.modules.stock.domain.StockReport;
import com.joeableframework.ecwms.modules.stock.domain.StockReportScope;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockPageQuery;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockReportQuery;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockReportRow;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockRow;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.ecwms.modules.stock.mapper.StockItemMapper;
import com.joeableframework.ecwms.modules.stock.service.IStockItemService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class StockItemService extends CrudService<StockItemMapper, StockItem> implements IStockItemService {

    @Override
    @Transactional(readOnly = true)
    @DataScope(selfWithinOrg = true)
    public PageResult<StockRow> listSummary(StockPageQuery query) {
        var page = getBaseMapper().selectSummary(Page.of(query.getPage(), query.getPageSize()), query);
        var rows = page.getRecords();
        if (!rows.isEmpty()) {
            var skuIds = rows.stream().map(StockRow::getSkuId).distinct().toList();
            splitUsed(rows, getBaseMapper().selectMoveSummary(query, skuIds), BalanceGroup::new);
        }
        return new PageResult<>(rows, page.getTotal());
    }

    @Override
    @Transactional(readOnly = true)
    @DataScope(selfWithinOrg = true)
    public PageResult<StockRow> listDetails(StockPageQuery query) {
        var page = getBaseMapper().selectDetails(Page.of(query.getPage(), query.getPageSize()), query);
        var rows = page.getRecords();
        if (!rows.isEmpty()) {
            var ids = rows.stream().map(StockRow::getStockItemId).toList();
            splitUsed(rows, getBaseMapper().selectMoveDetails(ids), StockRow::getStockItemId);
        }
        return new PageResult<>(rows, page.getTotal());
    }

    @Override
    @Transactional(readOnly = true)
    @DataScope(selfWithinOrg = true)
    public List<StockRow> listTotals(StockPageQuery query) {
        var rows = getBaseMapper().selectTotals(query);
        splitUsed(rows, getBaseMapper().selectMoveTotals(query), StockRow::getQtyUnit);
        return rows;
    }

    private static <K> void splitUsed(List<StockRow> rows, List<StockRow> moves, Function<StockRow, K> key) {
        var held = moves.stream().collect(Collectors.toMap(key, StockRow::getMoveUsedQty));
        for (var row : rows) {
            BigDecimal move = held.getOrDefault(key.apply(row), BigDecimal.ZERO);
            row.setMoveUsedQty(move);
            row.setLocoutUsedQty(row.getUsedQty().subtract(move));
        }
    }

    private record BalanceGroup(String warehouseId, String entrusterId, String shipperId, String skuId,
                                QcStatusEnum qcStatus, String qtyUnit, String pieceUnit) {
        BalanceGroup(StockRow row) {
            this(row.getWarehouseId(), row.getEntrusterId(), row.getShipperId(), row.getSkuId(),
                    row.getQcStatus(), row.getQtyUnit(), row.getPieceUnit());
        }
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
    public PageResult<AnalysisRow> listInventory(AnalysisQuery query, AnalysisScope scope) {
        var rows = getBaseMapper().selectInventory(null, query, scope);
        return new PageResult<>(rows, (long) rows.size());
    }

    @Override
    public PageResult<AnalysisRow> listRisk(AnalysisQuery query, AnalysisScope scope) {
        Page<AnalysisRow> page = scope.getView() != AnalysisView.WORKSPACE_ALERTS
                ? Page.of(query.getPage(), query.getPageSize()) : null;
        if (page != null) {
            page.setOptimizeCountSql(false);
        }
        var rows = getBaseMapper().selectRisk(page, query, scope);
        return new PageResult<>(rows, page == null ? rows.size() : page.getTotal());
    }

    @Override
    public List<StockItem> listByIdsForUpdate(Collection<String> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        return list(Wrappers.<StockItem>lambdaQuery().in(StockItem::getStockItemId, ids)
                .orderByAsc(StockItem::getStockItemId).last("FOR UPDATE"));
    }

    @Override
    public List<StockItem> listByWarehouseAndIds(String warehouseId, Collection<String> ids, boolean lock) {
        if (ids.isEmpty()) {
            return List.of();
        }
        return list(Wrappers.<StockItem>lambdaQuery()
                .eq(StockItem::getWarehouseId, warehouseId).in(StockItem::getStockItemId, ids)
                .orderByAsc(StockItem::getStockItemId).last(lock, "FOR UPDATE"));
    }

    @Override
    public List<StockItem> listByCountScopeForUpdate(LocnerCount count, Set<String> bins, List<String> changedIds) {
        return list(Wrappers.<StockItem>lambdaQuery().eq(StockItem::getWarehouseId, count.getWarehouseId())
                .eq(StockItem::getStockStage, StockStageEnum.STORED).gt(StockItem::getStockQty, BigDecimal.ZERO)
                .in(StockItem::getWareBinId, bins)
                .eq(count.getEntrusterId() != null, StockItem::getEntrusterId, count.getEntrusterId())
                .eq(count.getShipperId() != null, StockItem::getShipperId, count.getShipperId())
                .eq(count.getSkuId() != null, StockItem::getSkuId, count.getSkuId())
                .eq(count.getPalletNo() != null, StockItem::getPalletNo, count.getPalletNo())
                .eq(count.getQcStatus() != null, StockItem::getQcStatus, count.getQcStatus())
                .ge(count.getPutStartTime() != null, StockItem::getPutTime, count.getPutStartTime())
                .le(count.getPutEndTime() != null, StockItem::getPutTime, count.getPutEndTime())
                .in(!changedIds.isEmpty(), StockItem::getStockItemId, changedIds)
                .orderByAsc(StockItem::getStockItemId).last("FOR UPDATE"));
    }
}
