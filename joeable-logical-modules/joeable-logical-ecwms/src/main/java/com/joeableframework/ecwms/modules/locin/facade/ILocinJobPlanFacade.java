package com.joeableframework.ecwms.modules.locin.facade;

import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.PlanCancelParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.PlanCreateParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.PlanRecommendParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.PlanAdvice;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.PlanRecord;

import java.util.List;

public interface ILocinJobPlanFacade {

    R<List<PlanRecord>> doList(String locinJobId);

    R<PlanAdvice> doRecommend(PlanRecommendParam param);

    R<Void> doCreate(PlanCreateParam param);

    R<Void> doCancel(PlanCancelParam param);
}
