package com.joeableframework.ecwms.modules.locout.facade.support;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocoutStatusEnum;
import com.joeableframework.ecwms.common.enums.StockStageEnum;
import com.joeableframework.ecwms.modules.locner.guard.LocnerCountGuard;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.PickReallocateParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.TaskPlanLineParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.TaskPlanResult;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJob;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobPickItem;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobTaskItem;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobPickItemService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobTaskItemService;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockEvent;
import com.joeableframework.ecwms.modules.stock.ledger.StockLedger;
import com.joeableframework.ecwms.modules.stock.measure.StockMeasure;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;
import java.util.Objects;

/** 逐条提交独立事务。一个任务的所有来源必须同时满足，其他任务可独立失败。 */
@Component
@RequiredArgsConstructor
public class LocoutTaskAllocator {

    private final LocoutJobGuard locoutJobGuard;
    private final LocoutStockSource locoutStockSource;
    private final ILocoutJobTaskItemService taskService;
    private final ILocoutJobPickItemService pickService;
    private final LocoutPickPlanner locoutPickPlanner;
    private final StockLedger stockLedger;
    private final LocnerCountGuard locnerCountGuard;
    private final LocoutJobProgress locoutJobProgress;
    private final JsonMapper jsonMapper;

    @Transactional(isolation = Isolation.READ_COMMITTED, propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public TaskPlanResult apply(String warehouseId, TaskPlanLineParam line, String eventKey, boolean cancel) {
        var warehouse = locoutJobGuard.lock(warehouseId);
        var task = taskService.getOptById(line.getLocoutJobTaskItemId())
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "出库单据不存在"));
        var job = locoutJobGuard.job(warehouseId, task.getLocoutJobId());
        var key = (cancel ? "RELEASE/" : "RESERVE/") + task.getLocoutJobTaskItemId() + "/" + eventKey;
        if (stockLedger.find(key, line) != null) {
            var done = LocoutPickPlanner.describe(job, task);
            done.setSuccess(true);
            done.setMessage("本次操作已成功执行");
            return done;
        }
        if (!Objects.equals(line.getVersion(), task.getVersion())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        if (cancel) {
            return cancel(job, task, key, line);
        }
        requireUnplanned(job, task);
        var plan = locoutPickPlanner.compute(job, task, task.getTaskQty(), LocalDate.now(ZoneId.of(warehouse.getTimeZone())),
                Map.of(), line.getStocks(), false);
        var result = plan.getResult();
        if (!result.getSuccess()) {
            return result;
        }
        if (!Objects.equals(line.getFingerprint(), result.getFingerprint())) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "规则或库存来源已变化，请重新预览");
        }
        var event = stockLedger.begin(key, line, warehouseId, job.getSysOrgCode(), "w_locout_job", job.getLocoutJobId(), job.getLocoutJobNo());
        reserve(task, event, plan, null);
        return result;
    }

    public static void requireUnplanned(LocoutJob job, LocoutJobTaskItem task) {
        // 作业内其他明细可先完成拣货。此处按当前任务判断，不根据整单的部分拣货状态拒绝。
        if (job.getLocoutStatus().getCode() < LocoutStatusEnum.AUDITED.getCode() || job.getLocoutJobWaveId() != null
                || task.getLocoutStatus() != LocoutStatusEnum.AUDITED || task.getPlanQty().signum() != 0) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "仅已审核且未安排的任务可以生成计划");
        }
    }

    private TaskPlanResult cancel(LocoutJob job, LocoutJobTaskItem task, String key, TaskPlanLineParam line) {
        if (job.getLocoutJobWaveId() != null || task.getLocoutStatus() != LocoutStatusEnum.ALLOCATED
                || task.getPickQty().signum() != 0) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "仅未入波、未实拣的已安排任务允许取消计划");
        }
        var picks = pickService.list(Wrappers.<LocoutJobPickItem>lambdaQuery()
                .eq(LocoutJobPickItem::getLocoutJobTaskItemId, task.getLocoutJobTaskItemId())
                .ne(LocoutJobPickItem::getLocoutStatus, LocoutStatusEnum.VOID));
        if (picks.isEmpty() || picks.stream().map(LocoutJobPickItem::getPlanQty).reduce(BigDecimal.ZERO, BigDecimal::add)
                .compareTo(task.getTaskQty()) != 0) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "任务计划不完整");
        }
        var event = stockLedger.begin(key, line, job.getWarehouseId(), job.getSysOrgCode(), "w_locout_job",
                job.getLocoutJobId(), job.getLocoutJobNo());
        int index = 0;
        for (var pick : picks) {
            release(job, event, pick, ++index);
        }
        task.setPlanId(null);
        task.setPlanTime(null);
        if (!taskService.updateById(task)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        locoutJobProgress.refresh(task.getLocoutJobId());
        var result = LocoutPickPlanner.describe(job, task);
        result.setSuccess(true);
        return result;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void reallocate(String warehouseId, PickReallocateParam param) {
        var warehouse = locoutJobGuard.lock(warehouseId);
        var pick = pickService.getOptById(param.getLocoutJobPickItemId())
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "出库单据不存在"));
        var job = locoutJobGuard.job(warehouseId, pick.getLocoutJobId());
        String key = "REALLOCATE/" + param.getLocoutJobPickItemId() + "/" + param.getEventKey();
        if (stockLedger.find(key, param) != null) {
            return;
        }
        if (!Objects.equals(param.getVersion(), pick.getVersion())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        var task = taskService.getOptById(pick.getLocoutJobTaskItemId())
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "出库单据不存在"));
        if (param.getStocks().stream().anyMatch(row -> pick.getStockItemId().equals(row.getStockItemId()))) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "新来源不能包含原库存");
        }
        var plan = locoutPickPlanner.compute(job, task, pick.getPlanQty(), LocalDate.now(ZoneId.of(warehouse.getTimeZone())),
                Map.of(), param.getStocks(), true);
        if (!plan.getResult().getSuccess()) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "替换库存必须足额覆盖未拣数量");
        }
        var event = stockLedger.begin(key, param, warehouseId, job.getSysOrgCode(), "w_locout_job", job.getLocoutJobId(), job.getLocoutJobNo());
        release(job, event, pick, 1);
        reserve(task, event, plan, param);
    }

    private void release(LocoutJob job, StockEvent event, LocoutJobPickItem pick, int index) {
        if (pick.getLocoutStatus() != LocoutStatusEnum.ALLOCATED || pick.getPickQty().signum() != 0) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "仅可释放尚未实拣的计划行");
        }
        var stock = locoutStockSource.held(job, pick.getLocoutJobTaskItemId(), pick.getStockItemId(),
                pick.getSourceStockUsedId(), StockStageEnum.STORED, pick.getPlanQty());
        stockLedger.release(event, index, stock, pick.getPlanQty(), pick.getLocoutJobTaskItemId(), pick.getLocoutJobPickItemId());
        pick.setLocoutStatus(LocoutStatusEnum.VOID);
        pick.setCancelId(event.getOperatorId());
        pick.setCancelTime(event.getEventTime());
        if (!pickService.updateById(pick)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
    }

    private void reserve(LocoutJobTaskItem task, StockEvent event, LocoutPickPlanner.Plan plan, PickReallocateParam change) {
        int index = change == null ? 0 : 1;
        int precision = locoutStockSource.precision(task.getQtyUnit());
        var snapshot = jsonMapper.writeValueAsString(plan.getRule());
        for (var row : plan.getResult().getSources()) {
            if (row.getQty().stripTrailingZeros().scale() > precision) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "分配数量超出商品主单位精度");
            }
            var stock = plan.getStocks().get(row.getStockItemId());
            locnerCountGuard.checkWrite(event.getWarehouseId(), stock.getWareBinId());
            var pick = new LocoutJobPickItem();
            pick.setLocoutJobPickItemId(IdUtil.fastSimpleUUID());
            pick.setLocoutJobId(task.getLocoutJobId());
            pick.setLocoutJobTaskItemId(task.getLocoutJobTaskItemId());
            pick.setSysOrgCode(task.getSysOrgCode());
            pick.setLocoutStatus(LocoutStatusEnum.ALLOCATED);
            pick.setPickRuleId(plan.getRule().getRuleId());
            pick.setRuleSnapshot(snapshot);
            pick.setStockItemId(row.getStockItemId());
            pick.setWareBinId(stock.getWareBinId());
            pick.setWareBinCode(row.getWareBinCode());
            pick.setPalletNo(stock.getPalletNo());
            pick.setAreaUnit(stock.getAreaUnit());
            pick.setQtyUnit(stock.getQtyUnit());
            pick.setPieceUnit(stock.getPieceUnit());
            pick.setVolumeUnit(stock.getVolumeUnit());
            pick.setWeightUnit(stock.getWeightUnit());
            LocoutExecutionMeasure.plan(pick, StockMeasure.remaining(stock).take(row.getQty()));
            var zero = new StockMeasure(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                    BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
            LocoutExecutionMeasure.pick(pick, zero);
            LocoutExecutionMeasure.review(pick, zero);
            if (change != null) {
                pick.setParentPickItemId(change.getLocoutJobPickItemId());
                pick.setAdjustReason(change.getAdjustReason());
            }
            var hold = stockLedger.reserve(event, ++index, stock, row.getQty(), task.getLocoutJobTaskItemId(), pick.getLocoutJobPickItemId());
            pick.setSourceStockUsedId(hold.getStockUsedId());
            if (!pickService.save(pick)) {
                throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
            }
        }
        task.setPlanId(event.getOperatorId());
        task.setPlanTime(event.getEventTime());
        if (!taskService.updateById(task)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        locoutJobProgress.refresh(task.getLocoutJobId());
    }
}
