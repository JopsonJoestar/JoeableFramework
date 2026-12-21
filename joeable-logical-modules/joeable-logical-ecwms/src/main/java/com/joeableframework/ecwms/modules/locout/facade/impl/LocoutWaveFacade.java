package com.joeableframework.ecwms.modules.locout.facade.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocoutStatusEnum;
import com.joeableframework.ecwms.common.enums.StockStageEnum;
import com.joeableframework.ecwms.common.enums.WaveStatusEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.locout.convert.ExecutionConvert;
import com.joeableframework.ecwms.modules.locout.domain.LocoutPickGroupKey;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ExecutionLineParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ExecutionPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.WaveAuditParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.WaveCancelParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.WaveGroupParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.PickRow;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.WaveJobRow;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.WavePreview;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.WaveRow;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJob;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobPickItem;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobWave;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutOrder;
import com.joeableframework.ecwms.modules.locout.facade.ILocoutWaveFacade;
import com.joeableframework.ecwms.modules.locout.facade.support.LocoutJobGuard;
import com.joeableframework.ecwms.modules.locout.facade.support.LocoutStockSource;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobPickItemService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobWaveService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutOrderService;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.OrderSample;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleSimulateParam;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.RuleRow;
import com.joeableframework.ecwms.modules.rule.engine.RuleMatch;
import com.joeableframework.ecwms.modules.rule.facade.IWaveRuleFacade;
import com.joeableframework.security.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LocoutWaveFacade implements ILocoutWaveFacade {
    private final DataAccessScope dataAccessScope;
    private final LocoutJobGuard locoutJobGuard;
    private final LocoutStockSource locoutStockSource;
    private final ExecutionConvert executionConvert;
    private final ILocoutJobWaveService waveService;
    private final ILocoutJobService jobService;
    private final ILocoutOrderService orderService;
    private final ILocoutJobPickItemService pickService;
    private final IWaveRuleFacade waveRuleFacade;
    private final JsonMapper jsonMapper;

    @Value
    private static class Batch {
        RuleRow rule;
        List<LocoutJob> jobs;
        List<LocalDateTime> created;
    }

    @Override
    public PageResult<WaveRow> doPageGrid(ExecutionPageQuery param) {
        locoutJobGuard.readable(param.getWarehouseId());
        return waveService.listWaves(param);
    }

    @Override
    public PageResult<WaveJobRow> doListCandidates(ExecutionPageQuery param) {
        locoutJobGuard.readable(param.getWarehouseId());
        return waveService.listCandidates(param);
    }

    @Override
    @Transactional(readOnly = true)
    public List<WavePreview> doPreview(WaveGroupParam param) {
        locoutJobGuard.readable(param.getWarehouseId());
        return batches(param).stream().map(batch -> {
            var preview = new WavePreview();
            preview.setRuleName(batch.getRule() == null ? null : batch.getRule().getRuleName());
            preview.setJobs(batch.getJobs().stream().map(LocoutJob::getLocoutJobNo).toList());
            preview.setOrderCount(batch.getCreated().size());
            return preview;
        }).toList();
    }

    @Override
    @Transactional
    public List<String> doCreate(WaveGroupParam param) {
        var warehouse = locoutJobGuard.lock(param.getWarehouseId());
        List<String> result = new ArrayList<>();
        for (var batch : batches(param)) {
            var jobs = batch.getJobs();
            var sample = jobs.getFirst();
            var wave = new LocoutJobWave();
            wave.setWarehouseId(warehouse.getWarehouseId());
            wave.setSysOrgCode(warehouse.getSysOrgCode());
            wave.setLocoutJobWaveNo(waveService.getNextNumber(warehouse.getWarehouseCode(), warehouse.getTimeZone()));
            wave.setEntrusterId(sample.getEntrusterId());
            wave.setCarrierId(sample.getCarrierId());
            wave.setBonded(sample.getBonded());
            wave.setWaveStatus(WaveStatusEnum.DRAFT);
            wave.setOrderCreateStartTime(Collections.min(batch.getCreated()));
            wave.setOrderCreateEndTime(Collections.max(batch.getCreated()));
            wave.setRemark(param.getRemark());
            wave.setPickListPrintCount(0);
            if (batch.getRule() != null) {
                wave.setWaveRuleId(batch.getRule().getRuleId());
                wave.setMaxOrderCount(batch.getRule().getMaxOrderCount());
                wave.setRuleSnapshot(jsonMapper.writeValueAsString(batch.getRule()));
            }
            if (!waveService.save(wave)) {
                throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
            }
            int position = 0;
            for (var job : jobs) {
                job.setWaveOrder(++position);
                job.setLocoutJobWaveId(wave.getLocoutJobWaveId());
                if (!jobService.updateById(job)) {
                    throw new BusinessException(ResultCode.VERSION_CONFLICT);
                }
            }
            result.add(wave.getLocoutJobWaveId());
        }
        return result;
    }

    private List<Batch> batches(WaveGroupParam param) {
        Map<String, List<LocoutJob>> jobs = new LinkedHashMap<>();
        Map<String, OrderSample> orders = new LinkedHashMap<>();
        var versions = LocoutJobGuard.versions(param.getItems());
        for (var selection : versions.entrySet()) {
            var job = locoutJobGuard.job(param.getWarehouseId(), selection.getKey());
            LocoutJobGuard.requireVersion(selection.getValue(), job.getVersion());
            if (job.getLocoutJobWaveId() != null) {
                throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "作业已属于其他波次");
            }
            checkPlans(job);
            String number = Objects.requireNonNullElse(job.getLocoutOrderNo(), job.getLocoutJobNo());
            var members = jobs.computeIfAbsent(number, ignored -> new ArrayList<>());
            if (!members.isEmpty()) {
                requireSameScope(members.getFirst(), job);
            }
            members.add(job);
            if (!orders.containsKey(number)) {
                var sample = executionConvert.toSample(job);
                sample.setOrderNo(number);
                sample.setAudited(true);
                sample.setGrouped(false);
                sample.setCreated(job.getLocoutOrderId() == null ? job.getCreateTime()
                        : orderService.getOptById(job.getLocoutOrderId()).map(LocoutOrder::getCreateTime)
                        .orElseThrow(() -> new BusinessException(ResultCode.INVALID_REFERENCE, "缺少来源订单")));
                orders.put(number, sample);
            }
        }
        if (!param.getAutomatic()) {
            var members = jobs.values().stream().flatMap(List::stream).toList();
            members.forEach(job -> requireSameScope(members.getFirst(), job));
            return List.of(new Batch(null, members, orders.values().stream().map(OrderSample::getCreated).toList()));
        }
        if (orders.values().stream().anyMatch(sample -> sample.getCarrierId() == null)) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "规则组波需要指定有效的承运商");
        }
        var input = new RuleSimulateParam();
        input.setWarehouseId(param.getWarehouseId());
        input.setOrders(List.copyOf(orders.values()));
        var trial = waveRuleFacade.doSimulate(input).getData();
        List<Batch> batches = new ArrayList<>();
        for (var group : trial.getWaves()) {
            var members = group.getOrders().stream().flatMap(number -> jobs.get(number).stream()).toList();
            var rule = RuleMatch.select(trial.getSnapshots(), param.getWarehouseId(), group.getEntrusterId(), null,
                    group.getCarrierId()).orElseThrow(() -> new BusinessException(ResultCode.INVALID_REFERENCE, "缺少波次规则"));
            var times = group.getOrders().stream().map(number -> orders.get(number).getCreated()).toList();
            batches.add(new Batch(rule, members, times));
        }
        if (batches.isEmpty()) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "没有作业命中有效波次规则或时间窗口");
        }
        return batches;
    }

    static void requireSameScope(LocoutJob first, LocoutJob next) {
        if (!Objects.equals(first.getWarehouseId(), next.getWarehouseId())
                || !Objects.equals(first.getEntrusterId(), next.getEntrusterId())
                || !Objects.equals(first.getCarrierId(), next.getCarrierId())
                || !Objects.equals(first.getBonded(), next.getBonded())) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "同一波次的仓库、委托人、承运商及保税属性必须一致");
        }
    }

    private void checkPlans(LocoutJob job) {
        if (job.getLocoutStatus() != LocoutStatusEnum.ALLOCATED) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "只有全部计划已安排且未拣货的作业才能组波");
        }
        var lines = pickService.list(Wrappers.<LocoutJobPickItem>lambdaQuery()
                .eq(LocoutJobPickItem::getLocoutJobId, job.getLocoutJobId())
                .ne(LocoutJobPickItem::getLocoutStatus, LocoutStatusEnum.VOID));
        if (lines.isEmpty()) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE, "缺少有效拣货计划");
        }
        Map<String, BigDecimal> used = new HashMap<>();
        for (var row : lines) {
            dataAccessScope.requireVisible(row.getSysOrgCode(), row.getCreateId());
            if (row.getLocoutStatus() != LocoutStatusEnum.ALLOCATED || row.getExceptionReason() != null) {
                throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "已开拣或有未解决异常");
            }
            var total = used.merge(row.getSourceStockUsedId(), row.getPlanQty(), BigDecimal::add);
            locoutStockSource.held(job, row.getLocoutJobTaskItemId(), row.getStockItemId(), row.getSourceStockUsedId(),
                    StockStageEnum.STORED, total);
        }
    }

    private LocoutJobWave visible(String warehouseId, String id) {
        var wave = waveService.getOptById(id).filter(row -> warehouseId.equals(row.getWarehouseId()))
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "当前仓库没有该波次"));
        dataAccessScope.requireVisible(wave.getSysOrgCode(), wave.getCreateId());
        return wave;
    }

    @Override
    @Transactional
    public void doAuditById(WaveAuditParam param) {
        locoutJobGuard.lock(param.getWarehouseId());
        var wave = visible(param.getWarehouseId(), param.getLocoutJobWaveId());
        LocoutJobGuard.requireVersion(param.getVersion(), wave.getVersion());
        if (wave.getWaveStatus() != (param.getAudit() ? WaveStatusEnum.DRAFT : WaveStatusEnum.AUDITED)) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "当前波次状态不允许审核或撤审");
        }
        if (param.getAudit()) {
            for (var job : members(wave)) {
                dataAccessScope.requireService(job.getWarehouseId(), job.getEntrusterId());
                checkPlans(job);
            }
        }
        wave.setWaveStatus(param.getAudit() ? WaveStatusEnum.AUDITED : WaveStatusEnum.DRAFT);
        wave.setAuditId(param.getAudit() ? SecurityUtil.requireLoginUser().getSysUserId() : null);
        wave.setAuditTime(param.getAudit() ? LocalDateTime.now() : null);
        if (!waveService.updateById(wave)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
    }

    private List<LocoutJob> members(LocoutJobWave wave) {
        var rows = jobService.list(Wrappers.<LocoutJob>lambdaQuery()
                .eq(LocoutJob::getLocoutJobWaveId, wave.getLocoutJobWaveId())
                .eq(LocoutJob::getWarehouseId, wave.getWarehouseId()));
        if (rows.isEmpty()) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "波次没有有效作业");
        }
        rows.forEach(row -> dataAccessScope.requireVisible(row.getSysOrgCode(), row.getCreateId()));
        return rows;
    }

    @Override
    @Transactional
    public void doCancel(WaveCancelParam param) {
        locoutJobGuard.lock(param.getWarehouseId());
        var wave = visible(param.getWarehouseId(), param.getLocoutJobWaveId());
        LocoutJobGuard.requireVersion(param.getVersion(), wave.getVersion());
        if (wave.getWaveStatus() != WaveStatusEnum.DRAFT && wave.getWaveStatus() != WaveStatusEnum.AUDITED) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "已开拣的波次不允许作废");
        }
        for (var job : members(wave)) {
            if (job.getLocoutStatus() != LocoutStatusEnum.ALLOCATED || !jobService.clearWave(job)) {
                throw new BusinessException(ResultCode.VERSION_CONFLICT);
            }
        }
        wave.setWaveStatus(WaveStatusEnum.VOID);
        wave.setCancelReason(param.getReason());
        wave.setCancelId(SecurityUtil.requireLoginUser().getSysUserId());
        wave.setCancelTime(LocalDateTime.now());
        if (!waveService.updateById(wave)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
    }

    @Override
    public List<PickRow> doListPickItems(String warehouseId, String locoutJobWaveId) {
        locoutJobGuard.readable(warehouseId);
        var wave = visible(warehouseId, locoutJobWaveId);
        var jobs = members(wave).stream().collect(Collectors.toMap(LocoutJob::getLocoutJobId, Function.identity()));
        var query = new ExecutionPageQuery();
        query.setWarehouseId(warehouseId);
        query.setLocoutJobWaveId(locoutJobWaveId);
        query.setStatus(LocoutStatusEnum.ALLOCATED.getCode());
        Map<LocoutPickGroupKey, PickRow> grouped = new LinkedHashMap<>();
        for (var row : pickService.listJobPicks(query)) {
            var stock = locoutStockSource.stock(jobs.get(row.getLocoutJobId()), row.getStockItemId());
            var key = LocoutPickGroupKey.of(stock, locoutStockSource.origin(stock));
            if (row.getExceptionReason() != null) {
                continue;
            }
            var line = new ExecutionLineParam();
            line.setId(row.getLocoutJobPickItemId());
            line.setVersion(row.getVersion());
            var group = grouped.putIfAbsent(key, row);
            if (group == null) {
                row.setMembers(new ArrayList<>());
                row.getMembers().add(line);
                row.setGroupId(row.getLocoutJobPickItemId());
            } else {
                group.getMembers().add(line);
                group.setPlanQty(group.getPlanQty().add(row.getPlanQty()));
                group.setPlanPiece(group.getPlanPiece() == null || row.getPlanPiece() == null
                        ? null : group.getPlanPiece().add(row.getPlanPiece()));
            }
        }
        return List.copyOf(grouped.values());
    }
}
