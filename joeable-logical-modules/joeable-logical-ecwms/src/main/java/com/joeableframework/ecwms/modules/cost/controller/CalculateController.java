package com.joeableframework.ecwms.modules.cost.controller;

import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CalculateGenerateParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CalculatePreviewParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.CalculatePreview;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.CalculateResult;
import com.joeableframework.ecwms.modules.cost.facade.ICalculateFacade;
import com.joeableframework.security.annotation.HasPermission;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/cost/calculate")
@RequiredArgsConstructor
public class CalculateController {

    private final ICalculateFacade calculateFacade;

    @PostMapping("/preview")
    @HasPermission("Ecwms:Cost:Calculate:Preview")
    public R<List<CalculatePreview>> doPreview(@Valid @RequestBody CalculatePreviewParam param) {
        return R.ok(calculateFacade.doPreview(param));
    }

    @PostMapping("/generate")
    @HasPermission("Ecwms:Cost:Calculate:Generate")
    @SysLog(value = "批量生成费用单", module = "费用管理")
    public R<List<CalculateResult>> doGenerate(@Valid @RequestBody CalculateGenerateParam param) {
        return R.ok(calculateFacade.doGenerate(param));
    }
}
