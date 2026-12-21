package com.joeableframework.ecwms.modules.stock.facade;

import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.stock.domain.StockReport;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockReportQuery;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockReportResult;

public interface IStockReportFacade {

    R<StockReportResult> doPageGrid(StockReport report, StockReportQuery query);

    R<StockReportResult> doDetails(StockReport report, StockReportQuery query);

    R<StockReportResult> doTotals(StockReport report, StockReportQuery query);

    R<StockReportResult> doDistribution(StockReportQuery query);
}
