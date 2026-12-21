package com.joeableframework.ecwms.modules.locin.controller;

import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.PlanCancelParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.PlanCreateParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.PlanRecommendParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.PlanAdvice;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.PlanRecord;
import com.joeableframework.ecwms.modules.locin.facade.ILocinJobPlanFacade;
import com.joeableframework.security.annotation.HasPermission;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/locin/job-plan")
@RequiredArgsConstructor
public class LocinJobPlanController {

    private final ILocinJobPlanFacade locinJobPlanFacade;

    @GetMapping(RequestPathConstant.LIST)
    @HasPermission("Ecwms:Locin:JobPlan:List")
    public R<List<PlanRecord>> doList(@RequestParam("locinJobId") @NotBlank @Size(max = 32) String locinJobId) {
        return locinJobPlanFacade.doList(locinJobId);
    }

    @PostMapping("/recommend")
    @HasPermission("Ecwms:Locin:JobPlan:Recommend")
    public R<PlanAdvice> doRecommend(@Valid @RequestBody PlanRecommendParam param) {
        return locinJobPlanFacade.doRecommend(param);
    }

    @PostMapping(RequestPathConstant.CREATE)
    @HasPermission("Ecwms:Locin:JobPlan:Create")
    @SysLog(value = "新增上架计划", module = "上架计划")
    public R<Void> doCreate(@Valid @RequestBody PlanCreateParam param) {
        return locinJobPlanFacade.doCreate(param);
    }

    @PostMapping("/cancel")
    @HasPermission("Ecwms:Locin:JobPlan:Cancel")
    @SysLog(value = "取消上架计划", module = "上架计划")
    public R<Void> doCancel(@Valid @RequestBody PlanCancelParam param) {
        return locinJobPlanFacade.doCancel(param);
    }
}
