package com.joeableframework.ecwms.modules.analysis.controller;

import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.analysis.domain.AnalysisView;
import com.joeableframework.ecwms.modules.analysis.domain.dto.param.AnalysisQuery;
import com.joeableframework.ecwms.modules.analysis.domain.dto.result.AnalysisResult;
import com.joeableframework.ecwms.modules.analysis.facade.IAnalysisFacade;
import com.joeableframework.security.annotation.HasPermission;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/analysis/stock")
@RequiredArgsConstructor
public class AnalysisStockController {

    private final IAnalysisFacade analysisFacade;

    @GetMapping("/overview")
    @HasPermission("Ecwms:Analysis:Stock:Overview")
    public R<AnalysisResult> doOverview(@Valid @ModelAttribute AnalysisQuery query) {
        return analysisFacade.doQuery(AnalysisView.STOCK_OVERVIEW, query);
    }

    @GetMapping("/trend")
    @HasPermission("Ecwms:Analysis:Stock:Trend")
    public R<AnalysisResult> doTrend(@Valid @ModelAttribute AnalysisQuery query) {
        return analysisFacade.doQuery(AnalysisView.STOCK_TREND, query);
    }

    @GetMapping("/turnover")
    @HasPermission("Ecwms:Analysis:Stock:Turnover")
    public R<AnalysisResult> doTurnover(@Valid @ModelAttribute AnalysisQuery query) {
        return analysisFacade.doQuery(AnalysisView.STOCK_TURNOVER, query);
    }

    @GetMapping("/aging")
    @HasPermission("Ecwms:Analysis:Stock:Aging")
    public R<AnalysisResult> doAging(@Valid @ModelAttribute AnalysisQuery query) {
        return analysisFacade.doQuery(AnalysisView.STOCK_AGING, query);
    }

    @GetMapping("/expiry")
    @HasPermission("Ecwms:Analysis:Stock:Expiry")
    public R<AnalysisResult> doExpiry(@Valid @ModelAttribute AnalysisQuery query) {
        return analysisFacade.doQuery(AnalysisView.STOCK_EXPIRY, query);
    }
}
