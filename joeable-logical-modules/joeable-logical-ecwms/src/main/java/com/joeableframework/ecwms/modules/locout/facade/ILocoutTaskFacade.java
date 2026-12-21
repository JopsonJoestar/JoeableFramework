package com.joeableframework.ecwms.modules.locout.facade;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutJobTaskPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.PickReallocateParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.TaskPlanParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.TaskPlanPreviewParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.LocoutJobTaskItemRow;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.PlanSourceRow;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.TaskPlanResult;

import java.util.List;

public interface ILocoutTaskFacade {

    PageResult<LocoutJobTaskItemRow> doPageGrid(LocoutJobTaskPageQuery query);

    List<TaskPlanResult> doPlanPreview(TaskPlanPreviewParam param);

    List<TaskPlanResult> doPlan(TaskPlanParam param);

    List<TaskPlanResult> doCancelPlan(TaskPlanParam param);

    List<PlanSourceRow> doSources(String taskId);

    void doReallocate(PickReallocateParam param);
}
