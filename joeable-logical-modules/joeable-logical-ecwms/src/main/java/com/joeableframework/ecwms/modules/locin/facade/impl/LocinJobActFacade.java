package com.joeableframework.ecwms.modules.locin.facade.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocinStatusEnum;
import com.joeableframework.ecwms.common.enums.StockChangeEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Customer;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import com.joeableframework.ecwms.modules.basedata.service.IWareBinService;
import com.joeableframework.ecwms.modules.locin.convert.ReceiptConvert;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.CancelReceiptParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.ForceCompleteParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.ReceiveItemParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.ReceiveParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.BinScan;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.ReceiptRecord;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.TaskScan;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJob;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobActItem;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobTaskItem;
import com.joeableframework.ecwms.modules.locin.facade.ILocinJobActFacade;
import com.joeableframework.ecwms.modules.locin.facade.support.LocinJobActMeasure;
import com.joeableframework.ecwms.modules.locin.facade.support.LocinJobActPosting;
import com.joeableframework.ecwms.modules.locin.facade.support.LocinJobActScan;
import com.joeableframework.ecwms.modules.locin.facade.support.LocinJobGuard;
import com.joeableframework.ecwms.modules.locin.facade.support.LocinJobProgress;
import com.joeableframework.ecwms.modules.locin.facade.support.LocinOrderProgress;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobActItemService;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobTaskItemService;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockEventItem;
import com.joeableframework.ecwms.modules.stock.ledger.StockLedger;
import com.joeableframework.ecwms.modules.stock.service.IStockEventItemService;
import com.joeableframework.security.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LocinJobActFacade implements ILocinJobActFacade {

    private final LocinJobGuard locinJobGuard;
    private final LocinJobProgress locinJobProgress;
    private final LocinJobActScan locinJobActScan;
    private final DataAccessScope dataAccessScope;
    private final IWareBinService wareBinService;
    private final LocinOrderProgress locinOrderProgress;
    private final ILocinJobActItemService locinJobActItemService;
    private final ILocinJobTaskItemService locinJobTaskItemService;
    private final ICustomerService customerService;
    private final IStockEventItemService stockEventItemService;
    private final ReceiptConvert receiptConvert;
    private final StockLedger stockLedger;
    private final LocinJobActPosting locinJobActPosting;

    @Override
    public R<List<TaskScan>> doScanSku(String locinJobId, String barcode) {
        return R.ok(locinJobActScan.scan(locinJobGuard.requireJob(locinJobId), barcode, null));
    }

    @Override
    public R<List<TaskScan>> doScanPallet(String locinJobId, String palletNo) {
        return R.ok(locinJobActScan.scan(locinJobGuard.requireJob(locinJobId), null, palletNo));
    }

    @Override
    public R<BinScan> doScanBin(String locinJobId, String barcode) {
        return doScanBinByWarehouse(locinJobGuard.requireJob(locinJobId).getWarehouseId(), barcode);
    }

    @Override
    public R<BinScan> doScanBinByWarehouse(String warehouseId, String barcode) {
        dataAccessScope.requireWarehouse(warehouseId);
        var matches = wareBinService.listByScanCode(warehouseId, barcode, true);
        if (matches.size() != 1) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE, "未找到唯一的有效库位，请检查编码或条码");
        }
        return R.ok(receiptConvert.toBin(matches.getFirst()));
    }

    @Override
    public R<List<ReceiptRecord>> doRecords(String locinJobId) {
        locinJobGuard.requireJob(locinJobId);
        var records = locinJobActItemService.list(Wrappers.<LocinJobActItem>lambdaQuery().eq(LocinJobActItem::getLocinJobId, locinJobId));
        if (records.isEmpty()) {
            return R.ok(List.of());
        }
        var byId = records.stream().collect(Collectors.toMap(LocinJobActItem::getLocinJobActItemId, Function.identity()));
        var jobTasks = taskMap(locinJobId, records.stream().map(LocinJobActItem::getLocinJobTaskItemId).distinct().toList());
        var owners = customerService.listByIds(records.stream().map(LocinJobActItem::getShipperId).distinct().toList())
                .stream().collect(Collectors.toMap(Customer::getCustomerId, Customer::getCustomerName));
        var lines = stockEventItemService.list(Wrappers.<StockEventItem>lambdaQuery().in(StockEventItem::getBizItemId, byId.keySet())
                .eq(StockEventItem::getChangeType, StockChangeEnum.RECEIVE).gt(StockEventItem::getDeltaQty, BigDecimal.ZERO)
                .orderByDesc(StockEventItem::getCreateTime).orderByAsc(StockEventItem::getLineNo));
        return R.ok(lines.stream().map(line -> {
            var act = byId.get(line.getBizItemId());
            var task = jobTasks.get(act.getLocinJobTaskItemId());
            var result = receiptConvert.toRecord(act);
            receiptConvert.fillRecord(line, result);
            result.setCancelled(act.getLocinStatus() == LocinStatusEnum.VOID);
            result.setShipperName(owners.get(act.getShipperId()));
            result.setSkuCode(task.getSkuCode());
            result.setSkuName(task.getSkuName());
            return result;
        }).toList());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doReceive(ReceiveParam param) {
        var job = locinJobGuard.lockJob(param.getLocinJobId());
        var prior = stockLedger.find(job, StockChangeEnum.RECEIVE, param.getEventKey(), param);
        if (prior != null) {
            return R.ok(prior.getStockEventId());
        }
        locinJobGuard.checkVersion(job, param.getVersion());
        var ids = param.getItems().stream().map(ReceiveItemParam::getLocinJobTaskItemId).distinct().toList();
        var selected = taskMap(job.getLocinJobId(), ids);
        var event = stockLedger.begin(job, StockChangeEnum.RECEIVE, param.getEventKey(), param);
        locinJobActPosting.post(job, param, selected, event);
        finish(job, selected.values());
        return R.ok(event.getStockEventId());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doForceComplete(ForceCompleteParam param) {
        var job = locinJobGuard.lockJob(param.getLocinJobId());
        locinJobGuard.checkVersion(job, param.getVersion());
        var taskId = param.getLocinJobTaskItemId();
        var selected = locinJobTaskItemService.list(Wrappers.<LocinJobTaskItem>lambdaQuery().eq(LocinJobTaskItem::getLocinJobId, job.getLocinJobId())
                .eq(taskId != null, LocinJobTaskItem::getLocinJobTaskItemId, taskId)).stream()
                .filter(task -> !Boolean.TRUE.equals(task.getForced()) && task.getTaskQty().compareTo(
                        Objects.requireNonNullElse(task.getActQty(), BigDecimal.ZERO)) > 0).toList();
        if (selected.isEmpty()) {
            throw new BusinessException(ResultCode.INVALID_RESOURCE_STATE, "没有可结清的短收任务");
        }
        var now = LocalDateTime.now();
        var operator = SecurityUtil.requireLoginUser().getSysUserId();
        for (var task : selected) {
            locinJobGuard.requireOwner(job, task.getShipperId());
            task.setForced(true);
            task.setShortQty(task.getTaskQty().subtract(Objects.requireNonNullElse(task.getActQty(), BigDecimal.ZERO)));
            task.setForceId(operator);
            task.setForceTime(now);
        }
        finish(job, selected);
        return R.ok();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doCancelReceipt(CancelReceiptParam param) {
        var job = locinJobGuard.lockJob(param.getLocinJobId());
        locinJobGuard.checkVersion(job, param.getVersion());
        var lines = stockLedger.reverse(job, StockChangeEnum.RECEIVE, param.getStockEventId());
        var ids = lines.stream().map(StockEventItem::getBizItemId).distinct().toList();
        var records = locinJobActItemService.listByIds(ids);
        if (records.size() != ids.size()) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE);
        }
        var selected = taskMap(job.getLocinJobId(), records.stream().map(LocinJobActItem::getLocinJobTaskItemId).distinct().toList());
        for (var act : records) {
            if (!job.getLocinJobId().equals(act.getLocinJobId()) || act.getLocinStatus() == LocinStatusEnum.VOID
                    || act.getPlanQty().signum() != 0 || act.getPutQty().signum() != 0) {
                throw new BusinessException(ResultCode.INVALID_RESOURCE_STATE, "请先撤销上架并取消未完成计划");
            }
            act.setLocinStatus(LocinStatusEnum.VOID);
            if (!locinJobActItemService.updateById(act)) {
                throw new BusinessException(ResultCode.VERSION_CONFLICT);
            }
            var task = selected.get(act.getLocinJobTaskItemId());
            LocinJobActMeasure.undo(task, act);
            task.setForced(false);
            task.setShortQty(BigDecimal.ZERO);
            task.setForceId(null);
            task.setForceTime(null);
        }
        finish(job, selected.values());
        return R.ok();
    }

    private Map<String, LocinJobTaskItem> taskMap(String jobId, List<String> ids) {
        var selected = locinJobTaskItemService.list(Wrappers.<LocinJobTaskItem>lambdaQuery()
                .eq(LocinJobTaskItem::getLocinJobId, jobId).in(LocinJobTaskItem::getLocinJobTaskItemId, ids));
        if (selected.isEmpty() || selected.size() != ids.size()) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE, "任务与当前作业不匹配");
        }
        return selected.stream().collect(Collectors.toMap(LocinJobTaskItem::getLocinJobTaskItemId, Function.identity()));
    }

    private void finish(LocinJob job, Collection<LocinJobTaskItem> selected) {
        for (var task : selected) {
            task.setLocinStatus(LocinJobProgress.taskStatus(task));
            if (!locinJobTaskItemService.updateById(task)) {
                throw new BusinessException(ResultCode.VERSION_CONFLICT);
            }
        }
        locinJobProgress.refresh(job);
        if (job.getLocinOrderId() != null) {
            locinOrderProgress.refresh(job.getLocinOrderId());
        }
    }
}
