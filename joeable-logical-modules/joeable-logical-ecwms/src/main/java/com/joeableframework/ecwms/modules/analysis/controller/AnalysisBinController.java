package com.joeableframework.ecwms.modules.analysis.controller;

import com.joeableframework.core.constant.RequestPathConstant;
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
@RequestMapping("/analysis/bin")
@RequiredArgsConstructor
public class AnalysisBinController {

    private final IAnalysisFacade analysisFacade;

    @GetMapping("/overview")
    @HasPermission("Ecwms:Analysis:Bin:Overview")
    public R<AnalysisResult> doOverview(@Valid @ModelAttribute AnalysisQuery query) {
        return analysisFacade.doQuery(AnalysisView.BIN_OVERVIEW, query);
    }

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Ecwms:Analysis:Bin:Page")
    public R<AnalysisResult> doPageGrid(@Valid @ModelAttribute AnalysisQuery query) {
        return analysisFacade.doQuery(AnalysisView.BIN_PAGE, query);
    }

    @GetMapping("/details")
    @HasPermission("Ecwms:Analysis:Bin:Details")
    public R<AnalysisResult> doDetails(@Valid @ModelAttribute AnalysisQuery query) {
        return analysisFacade.doQuery(AnalysisView.BIN_DETAILS, query);
    }
}
