package com.joeableframework.ecwms.modules.analysis.facade;

import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.analysis.domain.AnalysisView;
import com.joeableframework.ecwms.modules.analysis.domain.dto.param.AnalysisQuery;
import com.joeableframework.ecwms.modules.analysis.domain.dto.result.AnalysisResult;

public interface IAnalysisFacade {
    R<AnalysisResult> doQuery(AnalysisView view, AnalysisQuery query);
}
