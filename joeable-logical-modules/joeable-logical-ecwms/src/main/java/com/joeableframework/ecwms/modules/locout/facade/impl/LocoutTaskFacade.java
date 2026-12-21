package com.joeableframework.ecwms.modules.locout.facade.impl;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Customer;
import com.joeableframework.ecwms.modules.basedata.service.BaseAccess;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import com.joeableframework.ecwms.modules.locner.facade.impl.CountGuard;
import com.joeableframework.ecwms.modules.locout.convert.LocoutJobTaskItemConvert;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutJobTaskPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.PickReallocateParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.TaskPlanLineParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.TaskPlanParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.TaskPlanPreviewParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.LocoutJobTaskItemRow;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.PlanSourceRow;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.TaskPlanResult;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJob;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobTaskItem;
import com.joeableframework.ecwms.modules.locout.facade.ILocoutTaskFacade;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobPickItemService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobTaskItemService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LocoutTaskFacade implements ILocoutTaskFacade {

    private final ILocoutJobTaskItemService taskService;
    private final ILocoutJobPickItemService pickService;
    private final ILocoutJobService jobService;
    private final ICustomerService customerService;
    private final LocoutJobTaskItemConvert convert;
    private final OutboundExecution execution;
    private final PickPlanning planning;
    private final TaskAllocation allocation;
    private final BaseAccess access;
    private final CountGuard countGuard;

    @Override
    public PageResult<LocoutJobTaskItemRow> doPageGrid(LocoutJobTaskPageQuery query) {
        countGuard.checkRead(query.getWarehouseId());
        var page = taskService.listPage(query);
        var tasks = page.getItems();
        if (tasks.isEmpty()) {
            return new PageResult<>(List.of(), page.getTotal());
        }
        var jobs = jobService.listByIds(tasks.stream().map(LocoutJobTaskItem::getLocoutJobId).distinct().toList())
                .stream().collect(Collectors.toMap(LocoutJob::getLocoutJobId, Function.identity()));
        var owners = customerService.listIdentitiesByIds(tasks.stream().map(LocoutJobTaskItem::getShipperId).distinct().toList())
                .stream().collect(Collectors.toMap(Customer::getCustomerId, Customer::getCustomerName));
        var rows = tasks.stream().map(task -> {
            var job = jobs.get(task.getLocoutJobId());
            if (job == null) {
                throw OutboundChecks.missing();
            }
            access.requireVisible(job.getSysOrgCode(), job.getCreateId());
            var row = convert.toRow(task);
            row.setLocoutJobNo(job.getLocoutJobNo());
            row.setLocoutJobWaveId(job.getLocoutJobWaveId());
            row.setWarehouseId(job.getWarehouseId());
            row.setShipperName(owners.get(task.getShipperId()));
            return row;
        }).toList();
        return new PageResult<>(rows, page.getTotal());
    }

    @Override
    public List<TaskPlanResult> doPlanPreview(TaskPlanPreviewParam param) {
        return batch(param.getItems(), null, false);
    }

    @Override
    public List<TaskPlanResult> doPlan(TaskPlanParam param) {
        return batch(param.getItems(), param.getEventKey(), false);
    }

    @Override
    public List<TaskPlanResult> doCancelPlan(TaskPlanParam param) {
        return batch(param.getItems(), param.getEventKey(), true);
    }

    private List<TaskPlanResult> batch(List<TaskPlanLineParam> selected, String eventKey, boolean cancel) {
        var ids = selected.stream().map(TaskPlanLineParam::getLocoutJobTaskItemId).distinct().toList();
        if (ids.size() != selected.size()) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "勾选的任务明细重复");
        }
        var tasks = taskService.listByIds(ids).stream()
                .collect(Collectors.toMap(LocoutJobTaskItem::getLocoutJobTaskItemId, Function.identity()));
        if (tasks.size() != selected.size()) {
            throw OutboundChecks.missing();
        }
        var jobIds = tasks.values().stream().map(LocoutJobTaskItem::getLocoutJobId).distinct().toList();
        var jobs = jobService.listByIds(jobIds).stream().collect(Collectors.toMap(LocoutJob::getLocoutJobId, Function.identity()));
        if (jobs.size() != jobIds.size()) {
            throw OutboundChecks.missing();
        }
        String warehouseId = jobs.values().iterator().next().getWarehouseId();
        var warehouse = execution.readable(warehouseId);
        for (var job : jobs.values()) {
            access.requireVisible(job.getSysOrgCode(), job.getCreateId());
            if (!warehouseId.equals(job.getWarehouseId())) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请勾选同一仓库的任务明细");
            }
            access.requireService(warehouseId, job.getEntrusterId());
        }

        var businessDate = LocalDate.now(ZoneId.of(warehouse.getTimeZone()));
        var earlier = new HashMap<String, PickPlanning.Projection>();
        var results = new ArrayList<TaskPlanResult>();
        for (var line : selected) {
            var task = tasks.get(line.getLocoutJobTaskItemId());
            var job = jobs.get(task.getLocoutJobId());
            try {
                if (eventKey == null) {
                    OutboundChecks.version(line.getVersion(), task.getVersion());
                    TaskAllocation.requireUnplanned(job, task);
                    var result = planning.compute(job, task, task.getTaskQty(), businessDate, earlier, line.getStocks(), false).getResult();
                    if (result.getSuccess()) {
                        result.getSources().forEach(source -> earlier.merge(source.getStockItemId(),
                                new PickPlanning.Projection(source.getQty(), 1), PickPlanning.Projection::plus));
                    }
                    results.add(result);
                } else {
                    results.add(allocation.apply(warehouseId, line, eventKey, cancel));
                }
            } catch (BusinessException exception) {
                var result = PickPlanning.describe(job, task);
                result.setSuccess(false);
                result.setMessage(exception.getMessage());
                results.add(result);
            }
        }
        return results;
    }

    @Override
    public List<PlanSourceRow> doSources(String taskId) {
        var task = taskService.getOptById(taskId).orElseThrow(OutboundChecks::missing);
        var job = visibleJob(task.getLocoutJobId());
        var warehouse = execution.readable(job.getWarehouseId());
        access.requireService(job.getWarehouseId(), job.getEntrusterId());
        return planning.compute(job, task, task.getTaskQty(), LocalDate.now(ZoneId.of(warehouse.getTimeZone())),
                Map.of(), null, true).getResult().getSources();
    }

    @Override
    public void doReallocate(PickReallocateParam param) {
        var pick = pickService.getOptById(param.getLocoutJobPickItemId()).orElseThrow(OutboundChecks::missing);
        allocation.reallocate(visibleJob(pick.getLocoutJobId()).getWarehouseId(), param);
    }

    private LocoutJob visibleJob(String jobId) {
        var job = jobService.getOptById(jobId).orElseThrow(OutboundChecks::missing);
        access.requireVisible(job.getSysOrgCode(), job.getCreateId());
        return job;
    }
}
