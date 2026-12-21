package com.joeableframework.ecwms.modules.stock.service;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.common.persistence.AppendOnlyOperations;
import com.joeableframework.ecwms.modules.analysis.domain.AnalysisScope;
import com.joeableframework.ecwms.modules.analysis.domain.dto.param.AnalysisQuery;
import com.joeableframework.ecwms.modules.analysis.domain.dto.result.AnalysisRow;
import com.joeableframework.ecwms.modules.stock.domain.StockReportScope;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockPageQuery;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockReportQuery;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockChargeActivity;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockReportRow;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockRow;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockEventItem;

import java.util.List;

public interface IStockEventItemService extends AppendOnlyOperations<StockEventItem> {

    PageResult<StockRow> listEvents(StockPageQuery query);

    List<StockChargeActivity> listChargeActivities(String warehouseId, String entrusterId);

    PageResult<StockReportRow> listReport(StockReportQuery query, StockReportScope scope);

    PageResult<AnalysisRow> listOperations(AnalysisQuery query, AnalysisScope scope);

    PageResult<AnalysisRow> listTurnover(AnalysisQuery query, AnalysisScope scope);

    PageResult<AnalysisRow> listMovement(AnalysisQuery query, AnalysisScope scope);
}
