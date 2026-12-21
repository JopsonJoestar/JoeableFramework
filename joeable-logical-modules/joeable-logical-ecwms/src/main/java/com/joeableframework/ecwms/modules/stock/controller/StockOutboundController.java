package com.joeableframework.ecwms.modules.stock.controller;

import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.stock.domain.StockReport;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockReportQuery;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockReportResult;
import com.joeableframework.ecwms.modules.stock.facade.IStockReportFacade;
import com.joeableframework.security.annotation.HasPermission;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/stock/outbound")
@RequiredArgsConstructor
public class StockOutboundController {

    private final IStockReportFacade stockReportFacade;

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Ecwms:Stock:Outbound:Page")
    public R<StockReportResult> doPageGrid(@Valid @ModelAttribute StockReportQuery query) {
        return stockReportFacade.doPageGrid(StockReport.OUTBOUND, query);
    }

    @GetMapping("/details")
    @HasPermission("Ecwms:Stock:Outbound:Details")
    public R<StockReportResult> doDetails(@Valid @ModelAttribute StockReportQuery query) {
        return stockReportFacade.doDetails(StockReport.OUTBOUND, query);
    }

    @GetMapping("/totals")
    @HasPermission("Ecwms:Stock:Outbound:Totals")
    public R<StockReportResult> doTotals(@Valid @ModelAttribute StockReportQuery query) {
        return stockReportFacade.doTotals(StockReport.OUTBOUND, query);
    }
}
