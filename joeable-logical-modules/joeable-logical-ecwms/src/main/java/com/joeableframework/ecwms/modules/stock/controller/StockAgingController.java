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
@RequestMapping("/stock/aging")
@RequiredArgsConstructor
public class StockAgingController {

    private final IStockReportFacade stockReportFacade;

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Ecwms:Stock:Aging:Page")
    public R<StockReportResult> doPageGrid(@Valid @ModelAttribute StockReportQuery query) {
        return stockReportFacade.doPageGrid(StockReport.AGING, query);
    }

    @GetMapping("/details")
    @HasPermission("Ecwms:Stock:Aging:Details")
    public R<StockReportResult> doDetails(@Valid @ModelAttribute StockReportQuery query) {
        return stockReportFacade.doDetails(StockReport.AGING, query);
    }

    @GetMapping("/totals")
    @HasPermission("Ecwms:Stock:Aging:Totals")
    public R<StockReportResult> doTotals(@Valid @ModelAttribute StockReportQuery query) {
        return stockReportFacade.doTotals(StockReport.AGING, query);
    }

    @GetMapping("/distribution")
    @HasPermission("Ecwms:Stock:Aging:Distribution")
    public R<StockReportResult> doDistribution(@Valid @ModelAttribute StockReportQuery query) {
        return stockReportFacade.doDistribution(query);
    }
}
