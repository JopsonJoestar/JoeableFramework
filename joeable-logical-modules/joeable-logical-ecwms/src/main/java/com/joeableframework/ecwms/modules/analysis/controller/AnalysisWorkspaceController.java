package com.joeableframework.ecwms.modules.analysis.controller;

import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.analysis.domain.AnalysisView;
import com.joeableframework.ecwms.modules.analysis.domain.dto.param.AnalysisQuery;
import com.joeableframework.ecwms.modules.analysis.domain.dto.result.AnalysisResult;
import com.joeableframework.ecwms.modules.analysis.facade.IAnalysisFacade;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/analysis/workspace")
@RequiredArgsConstructor
public class AnalysisWorkspaceController {

    private final IAnalysisFacade analysisFacade;

    @GetMapping("/overview")
    public R<AnalysisResult> doOverview(@Valid @ModelAttribute AnalysisQuery query) {
        return analysisFacade.doQuery(AnalysisView.WORKSPACE_OVERVIEW, query);
    }

    @GetMapping("/pending")
    public R<AnalysisResult> doPending(@Valid @ModelAttribute AnalysisQuery query) {
        return analysisFacade.doQuery(AnalysisView.WORKSPACE_PENDING, query);
    }

    @GetMapping("/alerts")
    public R<AnalysisResult> doAlerts(@Valid @ModelAttribute AnalysisQuery query) {
        return analysisFacade.doQuery(AnalysisView.WORKSPACE_ALERTS, query);
    }

    @GetMapping("/trend")
    public R<AnalysisResult> doTrend(@Valid @ModelAttribute AnalysisQuery query) {
        return analysisFacade.doQuery(AnalysisView.WORKSPACE_TREND, query);
    }
}
