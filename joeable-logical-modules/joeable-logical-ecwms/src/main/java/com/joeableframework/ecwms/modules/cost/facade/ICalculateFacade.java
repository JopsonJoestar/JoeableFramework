package com.joeableframework.ecwms.modules.cost.facade;

import com.joeableframework.ecwms.modules.cost.domain.dto.param.CalculateGenerateParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CalculatePreviewParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.CalculatePreview;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.CalculateResult;

import java.util.List;

public interface ICalculateFacade {

    List<CalculatePreview> doPreview(CalculatePreviewParam param);

    List<CalculateResult> doGenerate(CalculateGenerateParam param);
}
