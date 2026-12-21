package com.joeableframework.ecwms.modules.stock.service;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.analysis.domain.AnalysisScope;
import com.joeableframework.ecwms.modules.analysis.domain.dto.param.AnalysisQuery;
import com.joeableframework.ecwms.modules.analysis.domain.dto.result.AnalysisRow;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerCount;
import com.joeableframework.ecwms.modules.stock.domain.StockReportScope;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockPageQuery;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockReportQuery;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockReportRow;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockRow;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.Collection;
import java.util.List;
import java.util.Set;

public interface IStockItemService extends ICrudService<StockItem> {

    PageResult<StockRow> listSummary(StockPageQuery query);

    PageResult<StockRow> listDetails(StockPageQuery query);

    List<StockRow> listTotals(StockPageQuery query);

    PageResult<StockReportRow> listReport(StockReportQuery query, StockReportScope scope);

    PageResult<AnalysisRow> listInventory(AnalysisQuery query, AnalysisScope scope);

    PageResult<AnalysisRow> listRisk(AnalysisQuery query, AnalysisScope scope);

    List<StockItem> listByIdsForUpdate(Collection<String> ids);

    List<StockItem> listByWarehouseAndIds(String warehouseId, Collection<String> ids, boolean lock);

    List<StockItem> listByCountScopeForUpdate(LocnerCount count, Set<String> bins, List<String> changedIds);
}
