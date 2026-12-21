package com.joeableframework.ecwms.modules.locin.facade.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocinStatusEnum;
import com.joeableframework.ecwms.common.enums.StockChangeEnum;
import com.joeableframework.ecwms.common.enums.StockStageEnum;
import com.joeableframework.ecwms.common.enums.WareZoneModeEnum;
import com.joeableframework.ecwms.common.enums.WareZoneTypeEnum;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareBin;
import com.joeableframework.ecwms.modules.basedata.service.ISkuBarcodeService;
import com.joeableframework.ecwms.modules.locin.convert.LocinJobPutItemConvert;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.CancelPutawayParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.PutawayLine;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.PutawayParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.PendingPutaway;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.PutRecord;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobPlanItem;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobPutItem;
import com.joeableframework.ecwms.modules.locin.facade.ILocinJobPutFacade;
import com.joeableframework.ecwms.modules.locin.facade.support.LocinJobGuard;
import com.joeableframework.ecwms.modules.locin.facade.support.LocinJobPutProgress;
import com.joeableframework.ecwms.modules.locin.facade.support.LocinJobPutRecommendation;
import com.joeableframework.ecwms.modules.locin.facade.support.LocinJobPutSourceLoader;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobPutItemService;
import com.joeableframework.ecwms.modules.locner.guard.LocnerCountGuard;
import com.joeableframework.ecwms.modules.stock.capacity.StockCapacity;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockEvent;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockEventItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.ecwms.modules.stock.ledger.StockLedger;
import com.joeableframework.ecwms.modules.stock.measure.StockMeasure;
import com.joeableframework.ecwms.modules.stock.service.IStockEventItemService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LocinJobPutFacade implements ILocinJobPutFacade {

    private final ISkuBarcodeService skuBarcodeService;
    private final LocinJobGuard locinJobGuard;
    private final StockLedger stockLedger;
    private final IStockEventItemService stockEventItemService;
    private final ILocinJobPutItemService locinJobPutItemService;
    private final LocinJobPutItemConvert locinJobPutItemConvert;
    private final LocinJobPutSourceLoader locinJobPutSourceLoader;
    private final LocinJobPutProgress locinJobPutProgress;
    private final LocnerCountGuard locnerCountGuard;
    private final StockCapacity stockCapacity;
    private final LocinJobPutRecommendation locinJobPutRecommendation;

    @Override
    @Transactional(readOnly = true)
    public R<List<PendingPutaway>> doPendingPutaway(String locinJobId, String barcode) {
        var job = locinJobGuard.requireJob(locinJobId);
        var context = locinJobPutSourceLoader.load(job);
        String skuId = barcode == null ? null : skuBarcodeService.getEnabledByBarcode(job.getEntrusterId(), barcode)
                .orElseThrow(() -> new BusinessException(ResultCode.INVALID_REFERENCE, "当前委托人未维护有效商品条码")).getSkuId();
        var pending = context.getSources().values().stream().filter(s -> s.getStockQty().signum() > 0)
                .filter(s -> skuId == null || skuId.equals(s.getSkuId()))
                .sorted(Comparator.comparing((StockItem s) -> context.act(s).getReceiveTime())
                        .thenComparing(StockItem::getStockItemId)).toList();
        if (pending.isEmpty()) {
            return R.ok(List.of());
        }
        var names = locinJobPutSourceLoader.shipperNames(context);
        var rules = locinJobPutRecommendation.enabled(job);
        var space = stockCapacity.load(job.getWarehouseId(), Set.of(), false);
        return R.ok(pending.stream().map(source -> {
            var act = context.act(source);
            var row = locinJobPutItemConvert.toPending(source, context.getOrigins().get(source.getStockOriginId()));
            row.setLocinJobTaskItemId(act.getLocinJobTaskItemId());
            row.setShipperName(names.get(source.getShipperId()));
            row.setWareBinCode(act.getWareBinCode());
            row.setOriginalPalletNo(act.getPalletNo());
            row.setDecimalPlaces(space.precision(source));
            var plans = context.activePlans(source);
            row.setPlanQty(plans.stream().map(p -> p.getPlanQty().subtract(p.getPutQty())).reduce(BigDecimal.ZERO, BigDecimal::add));
            if (!plans.isEmpty()) {
                row.setPlanWareBinCode(plans.getFirst().getPlanWareBinCode());
            } else if (!rules.isEmpty()) {
                var rule = locinJobPutRecommendation.match(rules, source);
                var advice = locinJobPutRecommendation.compute(context, source, space, rule);
                if (!advice.getAllocations().isEmpty()) {
                    row.setPlanWareBinCode(advice.getAllocations().getFirst().getBin());
                }
            }
            return row;
        }).toList());
    }

    @Override
    @Transactional(readOnly = true)
    public R<List<PutRecord>> doRecords(String locinJobId) {
        var context = locinJobPutSourceLoader.load(locinJobGuard.requireJob(locinJobId));
        var records = locinJobPutItemService.listByJobId(locinJobId);
        if (records.isEmpty()) {
            return R.ok(List.of());
        }
        var eventIds = stockEventItemService.list(Wrappers.<StockEventItem>lambdaQuery()
                        .in(StockEventItem::getBizItemId, records.stream().map(LocinJobPutItem::getLocinJobPutItemId).toList())
                        .eq(StockEventItem::getChangeType, StockChangeEnum.PUTAWAY)
                        .eq(StockEventItem::getStockStage, StockStageEnum.STORED)
                        .gt(StockEventItem::getDeltaQty, BigDecimal.ZERO)).stream()
                .collect(Collectors.toMap(StockEventItem::getBizItemId, StockEventItem::getStockEventId));
        var byPlan = context.getPlans().stream().collect(Collectors.toMap(LocinJobPlanItem::getLocinJobPlanItemId,
                LocinJobPlanItem::getPlanWareBinCode));
        var names = locinJobPutSourceLoader.shipperNames(context);
        return R.ok(records.stream().map(record -> {
            var row = locinJobPutItemConvert.toRow(record, context.getOrigins().get(record.getStockOriginId()));
            var source = context.getSources().get(record.getSourceStockItemId());
            row.setQcStatus(source.getQcStatus());
            row.setShipperName(names.get(source.getShipperId()));
            row.setLocinJobTaskItemId(context.act(source).getLocinJobTaskItemId());
            row.setStockEventId(eventIds.get(record.getLocinJobPutItemId()));
            row.setCancelled(record.getLocinStatus() == LocinStatusEnum.VOID);
            row.setPlanWareBinCode(byPlan.get(record.getLocinJobPlanItemId()));
            return row;
        }).toList());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doPutaway(PutawayParam param) {
        var job = locinJobGuard.lockJob(param.getLocinJobId());
        var completed = stockLedger.find(job, StockChangeEnum.PUTAWAY, param.getEventKey(), param);
        if (completed != null) {
            return R.ok(completed.getStockEventId());
        }
        locinJobGuard.checkVersion(job, param.getVersion());
        var context = locinJobPutSourceLoader.load(job);
        var targets = param.getItems().stream().map(PutawayLine::getWareBinId).collect(Collectors.toSet());
        targets.forEach(id -> locnerCountGuard.checkWrite(job.getWarehouseId(), id));
        var space = stockCapacity.load(job.getWarehouseId(), targets, false);
        var event = stockLedger.begin(job, StockChangeEnum.PUTAWAY, param.getEventKey(), param);
        var affected = new HashSet<String>();
        var owners = new HashSet<String>();
        int pair = 0;
        for (var line : param.getItems()) {
            var source = context.requireSource(line.getStockItemId());
            if (owners.add(source.getShipperId())) {
                locinJobGuard.requireOwner(job, source.getShipperId());
            }
            var bin = LocinJobPutRecommendation.target(job, source, line.getWareBinId(), line.getQty(), space);
            BigDecimal remaining = line.getQty();
            // 优先核销实际库位上的计划，再按生成顺序释放其他计划容量。
            var active = context.activePlans(source).stream()
                    .sorted(Comparator.comparing(p -> !line.getWareBinId().equals(p.getWareBinId()))).toList();
            for (var plan : active) {
                var qty = remaining.min(plan.getPlanQty().subtract(plan.getPutQty()));
                move(context, event, ++pair, source, bin, line.getPalletNo(), qty, plan);
                remaining = remaining.subtract(qty);
                if (remaining.signum() == 0) {
                    break;
                }
            }
            if (remaining.signum() > 0) {
                move(context, event, ++pair, source, bin, line.getPalletNo(), remaining, null);
            }
            affected.add(context.act(source).getLocinJobTaskItemId());
        }
        // 以转移后余额和核销后余量统一校验，避免同一份计划重复占用库位。
        var current = stockCapacity.load(job.getWarehouseId(), targets, true);
        for (var line : param.getItems()) {
            var target = LocinJobPutRecommendation.target(job, context.getSources().get(line.getStockItemId()),
                    line.getWareBinId(), line.getQty(), current);
            if (!target.getWareZoneId().equals(space.getBins().get(line.getWareBinId()).getWareZoneId())) {
                throw new BusinessException(ResultCode.VERSION_CONFLICT);
            }
        }
        locinJobPutProgress.refresh(context, affected);
        return R.ok(event.getStockEventId());
    }

    private void move(LocinJobPutSourceLoader.Context context, StockEvent event, int pair, StockItem source, WareBin bin,
                      String palletNo, BigDecimal qty, LocinJobPlanItem plan) {
        var amount = StockMeasure.remaining(source).take(qty);
        var target = locinJobPutItemConvert.toStored(source);
        target.setPalletNo(StrUtil.isBlank(palletNo) ? null : palletNo);
        target.setWareZoneId(bin.getWareZoneId());
        target.setWareBinId(bin.getWareBinId());
        target.setPutTime(event.getEventTime());
        target.setStockQty(amount.getQty());
        target.setStockPiece(amount.getPiece());
        target.setStockVolume(amount.getVolume());
        target.setStockGrossWeight(amount.getGross());
        target.setStockNetWeight(amount.getNet());
        target.setStockArea(amount.getArea());
        String id = IdWorker.get32UUID();
        stockLedger.transfer(event, pair, source, target, id);
        var put = locinJobPutItemConvert.toEntity(target);
        var act = context.act(source);
        put.setLocinJobPutItemId(id);
        put.setLocinJobId(context.getJob().getLocinJobId());
        put.setLocinJobActItemId(act.getLocinJobActItemId());
        put.setSourceStockItemId(source.getStockItemId());
        put.setWareBinCode(bin.getWareBinCode());
        put.setPutId(event.getOperatorId());
        if (plan != null) {
            put.setLocinJobPlanItemId(plan.getLocinJobPlanItemId());
            if (!bin.getWareBinId().equals(plan.getWareBinId())) {
                put.setRemark("实际库位与计划不一致，原计划已按实际数量核销");
            }
        }
        if (!locinJobPutItemService.save(put)) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
        }
        locinJobPutProgress.apply(act, plan, amount, false);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doCancelPutaway(CancelPutawayParam param) {
        var job = locinJobGuard.lockJob(param.getLocinJobId());
        locinJobGuard.checkVersion(job, param.getVersion());
        var lines = stockLedger.reverse(job, StockChangeEnum.PUTAWAY, param.getStockEventId());
        lines.stream().filter(row -> row.getDeltaQty().signum() > 0)
                .forEach(row -> locnerCountGuard.checkWrite(job.getWarehouseId(), row.getWareBinId()));
        var context = locinJobPutSourceLoader.load(job);
        var planMap = context.getPlans().stream().collect(Collectors.toMap(LocinJobPlanItem::getLocinJobPlanItemId, Function.identity()));
        var ids = lines.stream().map(StockEventItem::getBizItemId).collect(Collectors.toSet());
        var rows = locinJobPutItemService.listByIds(ids);
        if (rows.size() != ids.size()) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE);
        }
        var targets = new HashSet<String>();
        var receiving = new HashSet<String>();
        var affected = new HashSet<String>();
        for (var put : rows) {
            if (!job.getLocinJobId().equals(put.getLocinJobId()) || put.getLocinStatus() != LocinStatusEnum.STORED) {
                throw new BusinessException(ResultCode.INVALID_RESOURCE_STATE);
            }
            var source = context.requireSource(put.getSourceStockItemId());
            locinJobGuard.requireOwner(job, source.getShipperId());
            var act = context.act(source);
            var plan = planMap.get(put.getLocinJobPlanItemId());
            var amount = new StockMeasure(put.getPutQty(), put.getPutPiece(), put.getPutArea(), put.getPutVolume(),
                    put.getPutGrossWeight(), put.getPutNetWeight());
            locinJobPutProgress.apply(act, plan, amount, true);
            put.setLocinStatus(LocinStatusEnum.VOID);
            if (!locinJobPutItemService.updateById(put)) {
                throw new BusinessException(ResultCode.VERSION_CONFLICT);
            }
            if (plan != null && plan.getLocinStatus() != LocinStatusEnum.VOID) {
                targets.add(plan.getWareBinId());
            }
            receiving.add(source.getWareBinId());
            affected.add(act.getLocinJobTaskItemId());
        }
        targets.addAll(receiving);
        var current = stockCapacity.load(job.getWarehouseId(), targets, true);
        for (String binId : receiving) {
            var zone = current.getZones().get(current.getBins().get(binId).getWareZoneId());
            if (!Boolean.TRUE.equals(zone.getEnabled()) || zone.getWareZoneType() != WareZoneTypeEnum.RECEIVING
                    || zone.getWareZoneMode() != (job.getBonded() ? WareZoneModeEnum.BONDED : WareZoneModeEnum.GENERAL)) {
                throw new BusinessException(ResultCode.INVALID_RESOURCE_STATE, "原收货区已不可用");
            }
        }
        locinJobPutProgress.refresh(context, affected);
        return R.ok();
    }
}
