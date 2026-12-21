package com.joeableframework.ecwms.modules.locout.facade.impl;

import cn.hutool.core.util.StrUtil;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.ExpiryTypeEnum;
import com.joeableframework.ecwms.common.enums.LocoutStatusEnum;
import com.joeableframework.ecwms.common.enums.StockStageEnum;
import com.joeableframework.ecwms.common.enums.WareZoneModeEnum;
import com.joeableframework.ecwms.common.enums.WareZoneTypeEnum;
import com.joeableframework.ecwms.common.enums.WaveStatusEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareBin;
import com.joeableframework.ecwms.modules.locout.convert.ExecutionConvert;
import com.joeableframework.ecwms.modules.locout.domain.LocoutPickGroupKey;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ExecutionPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.PickConfirmParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.PickExceptionParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.PickRollbackParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.PickRow;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJob;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobPickItem;
import com.joeableframework.ecwms.modules.locout.facade.ILocoutPickFacade;
import com.joeableframework.ecwms.modules.locout.facade.support.LocoutExecutionMeasure;
import com.joeableframework.ecwms.modules.locout.facade.support.LocoutJobGuard;
import com.joeableframework.ecwms.modules.locout.facade.support.LocoutJobProgress;
import com.joeableframework.ecwms.modules.locout.facade.support.LocoutStockSource;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobPickItemService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobWaveService;
import com.joeableframework.ecwms.modules.stock.capacity.StockCapacity;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockEvent;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockOrigin;
import com.joeableframework.ecwms.modules.stock.ledger.StockLedger;
import com.joeableframework.ecwms.modules.stock.measure.StockMeasure;
import com.joeableframework.security.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class LocoutPickFacade implements ILocoutPickFacade {

    private final LocoutJobGuard locoutJobGuard;
    private final LocoutStockSource locoutStockSource;
    private final ExecutionConvert executionConvert;
    private final DataAccessScope dataAccessScope;
    private final ILocoutJobPickItemService pickService;
    private final ILocoutJobWaveService waveService;
    private final StockLedger stockLedger;
    private final StockCapacity stockCapacity;
    private final LocoutJobProgress locoutJobProgress;

    @Override
    public PageResult<PickRow> doPageGrid(ExecutionPageQuery param) {
        locoutJobGuard.readable(param.getWarehouseId());
        return pickService.listPicks(param);
    }

    @Override
    @Transactional
    public void doConfirm(PickConfirmParam param) {
        var warehouse = locoutJobGuard.lock(param.getWarehouseId());
        String key = "PICK/" + param.getWarehouseId() + "/" + param.getEventKey();
        if (stockLedger.find(key, param) != null) {
            return;
        }
        if ((param.getLocoutJobId() == null) == (param.getLocoutJobWaveId() == null)) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请选择按单拣货或波次拣货");
        }
        var versions = LocoutJobGuard.versions(param.getItems());
        var lines = new ArrayList<>(pickService.listByIds(versions.keySet()));
        if (lines.size() != versions.size()) {
            throw new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "拣货计划不存在");
        }
        Map<String, LocoutJob> jobs = new LinkedHashMap<>();
        for (var line : lines) {
            dataAccessScope.requireVisible(line.getSysOrgCode(), line.getCreateId());
            LocoutJobGuard.requireVersion(versions.get(line.getLocoutJobPickItemId()), line.getVersion());
            var job = jobs.computeIfAbsent(line.getLocoutJobId(), id -> locoutJobGuard.job(warehouse.getWarehouseId(), id));
            if (!Objects.equals(job.getLocoutJobWaveId(), param.getLocoutJobWaveId())
                    || param.getLocoutJobId() != null && !job.getLocoutJobId().equals(param.getLocoutJobId())
                    || line.getLocoutStatus() != LocoutStatusEnum.ALLOCATED || line.getExceptionReason() != null
                    || line.getPickQty().signum() != 0) {
                throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "当前计划不属于该作业、波次或不可执行");
            }
        }
        var event = begin(param, key, jobs.values().iterator().next());
        lines.sort(Comparator.comparingInt((LocoutJobPickItem it) -> Objects.requireNonNullElse(
                jobs.get(it.getLocoutJobId()).getWaveOrder(), 0)).thenComparing(LocoutJobPickItem::getLocoutJobPickItemId));
        var target = locoutJobGuard.scanBin(warehouse.getWarehouseId(), param.getTargetBin());
        var from = locoutJobGuard.scanBin(warehouse.getWarehouseId(), param.getSourceBin());
        if (from.getWareBinId().equals(target.getWareBinId())) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "来源与复核库位不能相同");
        }
        var space = stockCapacity.load(warehouse.getWarehouseId(), Set.of(target.getWareBinId(), from.getWareBinId()), false);
        var day = LocalDate.now(ZoneId.of(warehouse.getTimeZone()));
        LocoutPickGroupKey group = null;
        BigDecimal remaining = param.getQty();
        int pair = 0;
        for (var line : lines) {
            var job = jobs.get(line.getLocoutJobId());
            var qty = line.getPlanQty().min(remaining);
            var source = locoutStockSource.held(job, line.getLocoutJobTaskItemId(), line.getStockItemId(),
                    line.getSourceStockUsedId(), StockStageEnum.STORED, line.getPlanQty());
            var origin = locoutStockSource.origin(source);
            checkBins(space, source, origin, from, target);
            LocalDate expiry = origin.getExpiryDate();
            if (expiry == null && origin.getExpiryDays() != null && origin.getExpiryType() != null) {
                var date = origin.getExpiryType() == ExpiryTypeEnum.PRODUCTION
                        ? origin.getProductionDate() : origin.getReceiveTime().toLocalDate();
                expiry = date == null ? null : date.plusDays(origin.getExpiryDays());
            }
            if (expiry != null && expiry.isBefore(day) || !job.getBonded().equals(origin.getBonded())
                    || qty.stripTrailingZeros().scale() > space.precision(source)) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "效期、监管属性或拣货精度不符");
            }
            var actual = LocoutPickGroupKey.of(source, origin);
            if (group != null && !group.equals(actual)) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "仅允许同一组实物合拣");
            }
            group = actual;
            if (!param.getBarcode().equals(source.getPalletNo())) {
                locoutStockSource.checkSku(origin, param.getBarcode());
            }
            if (qty.signum() > 0) {
                transfer(event, ++pair, line, source, target, param.getTargetPalletNo(), qty);
                remaining = remaining.subtract(qty);
            }
        }
        if (remaining.signum() > 0) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "实拣量超过选择的计划数量");
        }
        stockCapacity.load(warehouse.getWarehouseId(), Set.of(target.getWareBinId()), true);
        jobs.keySet().forEach(locoutJobProgress::refresh);
    }

    private StockEvent begin(PickConfirmParam param, String key, LocoutJob job) {
        if (param.getLocoutJobWaveId() == null) {
            return stockLedger.begin(key, param, job.getWarehouseId(), job.getSysOrgCode(), "w_locout_job",
                    job.getLocoutJobId(), job.getLocoutJobNo());
        }
        var wave = waveService.getOptById(param.getLocoutJobWaveId())
                .filter(it -> job.getWarehouseId().equals(it.getWarehouseId()))
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "波次不存在"));
        dataAccessScope.requireVisible(wave.getSysOrgCode(), wave.getCreateId());
        if (wave.getWaveStatus() != WaveStatusEnum.AUDITED && wave.getWaveStatus() != WaveStatusEnum.PICKING) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "波次尚未审核或已经完成");
        }
        return stockLedger.begin(key, param, wave.getWarehouseId(), wave.getSysOrgCode(), "w_locout_job_wave",
                wave.getLocoutJobWaveId(), wave.getLocoutJobWaveNo());
    }

    private void checkBins(StockCapacity.Space space, StockItem source, StockOrigin origin, WareBin from, WareBin target) {
        var zone = space.getZones().get(target.getWareZoneId());
        var original = space.getZones().get(from.getWareZoneId());
        var mode = origin.getBonded() ? WareZoneModeEnum.BONDED : WareZoneModeEnum.GENERAL;
        if (!Boolean.TRUE.equals(zone.getEnabled()) || !Boolean.TRUE.equals(original.getEnabled())
                || zone.getWareZoneMode() != mode || original.getWareZoneMode() != mode
                || !from.getWareBinId().equals(source.getWareBinId())
                || original.getWareZoneType() != WareZoneTypeEnum.STORAGE && original.getWareZoneType() != WareZoneTypeEnum.PICKING
                || zone.getWareZoneType() != WareZoneTypeEnum.REVIEW) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "来源库位错误或复核库区、监管属性不符");
        }
    }

    private void transfer(StockEvent event, int pair, LocoutJobPickItem line, StockItem source, WareBin bin,
                          String palletNo, BigDecimal qty) {
        var part = StockMeasure.remaining(source).take(qty);
        var plan = LocoutExecutionMeasure.plan(line);
        if (qty.compareTo(plan.getQty()) < 0) {
            pending(line, plan.subtract(plan.take(qty)));
            LocoutExecutionMeasure.plan(line, plan.take(qty));
        }
        var target = executionConvert.target(source);
        target.setWareBinId(bin.getWareBinId());
        target.setWareZoneId(bin.getWareZoneId());
        target.setStockStage(StockStageEnum.REVIEW);
        target.setPalletNo(StrUtil.isBlank(palletNo) ? null : palletNo);
        LocoutExecutionMeasure.stock(target, part);
        var held = stockLedger.pick(event, pair, source, target, line.getLocoutJobTaskItemId(), line.getLocoutJobPickItemId());
        line.setTargetStockItemId(target.getStockItemId());
        line.setTargetStockUsedId(held.getStockUsedId());
        line.setTargetWareBinId(bin.getWareBinId());
        line.setTargetWareBinCode(bin.getWareBinCode());
        line.setTargetPalletNo(target.getPalletNo());
        line.setStockEventId(event.getStockEventId());
        line.setPickId(event.getOperatorId());
        line.setPickTime(event.getEventTime());
        line.setLocoutStatus(LocoutStatusEnum.PICKED);
        LocoutExecutionMeasure.pick(line, part);
        if (!pickService.updateById(line)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
    }

    private void pending(LocoutJobPickItem original, StockMeasure remainder) {
        var line = executionConvert.remainder(original);
        line.setLocoutStatus(LocoutStatusEnum.ALLOCATED);
        LocoutExecutionMeasure.plan(line, remainder);
        var zero = new StockMeasure(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO);
        LocoutExecutionMeasure.pick(line, zero);
        LocoutExecutionMeasure.review(line, zero);
        if (!pickService.save(line)) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
        }
    }

    @Override
    @Transactional
    public void doException(PickExceptionParam param) {
        locoutJobGuard.lock(param.getWarehouseId());
        var line = selected(param.getLocoutJobPickItemId(), param.getVersion());
        locoutJobGuard.job(param.getWarehouseId(), line.getLocoutJobId());
        if (line.getLocoutStatus() != LocoutStatusEnum.ALLOCATED || line.getExceptionReason() != null) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "仅待拣明细可以反馈异常");
        }
        line.setExceptionReason(param.getReason());
        line.setExceptionId(SecurityUtil.requireLoginUser().getSysUserId());
        line.setExceptionTime(LocalDateTime.now());
        if (!pickService.updateById(line)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
    }

    private LocoutJobPickItem selected(String id, Long version) {
        var line = pickService.getOptById(id)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "拣货计划不存在"));
        dataAccessScope.requireVisible(line.getSysOrgCode(), line.getCreateId());
        LocoutJobGuard.requireVersion(version, line.getVersion());
        return line;
    }

    @Override
    @Transactional
    public void doRollback(PickRollbackParam param) {
        locoutJobGuard.lock(param.getWarehouseId());
        String key = "ROLLBACK/" + param.getWarehouseId() + "/" + param.getEventKey();
        if (stockLedger.find(key, param) != null) {
            return;
        }
        var line = selected(param.getLocoutJobPickItemId(), param.getVersion());
        var job = locoutJobGuard.job(param.getWarehouseId(), line.getLocoutJobId());
        if (line.getLocoutStatus() != LocoutStatusEnum.PICKED || line.getReviewQty().signum() != 0) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "请选择已拣货且尚未复核的明细");
        }
        var source = locoutStockSource.stock(job, line.getStockItemId());
        var target = locoutStockSource.held(job, line.getLocoutJobTaskItemId(), line.getTargetStockItemId(),
                line.getTargetStockUsedId(), StockStageEnum.REVIEW, line.getPickQty());
        var bins = stockCapacity.load(job.getWarehouseId(), Set.of(source.getWareBinId(), target.getWareBinId()), false);
        checkBins(bins, source, locoutStockSource.origin(source), bins.getBins().get(source.getWareBinId()),
                bins.getBins().get(target.getWareBinId()));
        if (target.getStockQty().compareTo(line.getPickQty()) != 0 || !Objects.equals(line.getPalletNo(), source.getPalletNo())) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "复核区库存或原托盘发生变化");
        }
        var event = stockLedger.begin(key, param, job.getWarehouseId(), job.getSysOrgCode(),
                "w_locout_job", job.getLocoutJobId(), job.getLocoutJobNo());
        stockLedger.rollbackPick(event, 1, source, target, line.getLocoutJobTaskItemId(), line.getLocoutJobPickItemId());
        stockCapacity.load(job.getWarehouseId(), Set.of(source.getWareBinId()), true);
        line.setCancelId(event.getOperatorId());
        line.setCancelTime(event.getEventTime());
        line.setLocoutStatus(LocoutStatusEnum.VOID);
        if (!pickService.updateById(line)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        pending(line, LocoutExecutionMeasure.plan(line));
        locoutJobProgress.refresh(job.getLocoutJobId());
    }
}
