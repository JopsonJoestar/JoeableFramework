package com.joeableframework.ecwms.modules.locout.controller;

import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutJobTaskPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.TaskPlanParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.TaskPlanPreviewParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.LocoutJobTaskItemRow;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.PlanSourceRow;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.TaskPlanResult;
import com.joeableframework.ecwms.modules.locout.facade.ILocoutTaskFacade;
import com.joeableframework.security.annotation.HasPermission;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/locout/job-task")
@RequiredArgsConstructor
public class LocoutTaskController {

    private final ILocoutTaskFacade taskFacade;

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Ecwms:Locout:JobTask:Page")
    public R<PageResult<LocoutJobTaskItemRow>> doPageGrid(@Valid @ModelAttribute LocoutJobTaskPageQuery query) {
        return R.ok(taskFacade.doPageGrid(query));
    }

    @PostMapping("/plan-preview")
    @HasPermission("Ecwms:Locout:JobTask:PlanPreview")
    public R<List<TaskPlanResult>> doPlanPreview(@Valid @RequestBody TaskPlanPreviewParam param) {
        return R.ok(taskFacade.doPlanPreview(param));
    }

    @PostMapping("/plan")
    @HasPermission("Ecwms:Locout:JobTask:Plan")
    @SysLog(value = "按任务明细安排拣货计划", module = "出库作业")
    public R<List<TaskPlanResult>> doPlan(@Valid @RequestBody TaskPlanParam param) {
        return R.ok(taskFacade.doPlan(param));
    }

    @PostMapping("/cancel-plan")
    @HasPermission("Ecwms:Locout:JobTask:CancelPlan")
    @SysLog(value = "取消任务明细拣货计划", module = "出库作业")
    public R<List<TaskPlanResult>> doCancelPlan(@Valid @RequestBody TaskPlanParam param) {
        return R.ok(taskFacade.doCancelPlan(param));
    }

    @GetMapping("/sources")
    @HasPermission("Ecwms:Locout:JobTask:Sources")
    public R<List<PlanSourceRow>> doSources(@RequestParam("locoutJobTaskItemId") @NotBlank @Size(max = 32) String taskId) {
        return R.ok(taskFacade.doSources(taskId));
    }
}
