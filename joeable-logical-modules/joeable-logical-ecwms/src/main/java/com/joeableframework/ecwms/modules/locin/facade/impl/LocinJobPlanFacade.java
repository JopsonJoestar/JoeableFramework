package com.joeableframework.ecwms.modules.locin.facade.impl;

import cn.hutool.core.util.StrUtil;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocinStatusEnum;
import com.joeableframework.ecwms.modules.locin.convert.LocinJobPlanItemConvert;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.PlanCancelParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.PlanCreateParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.PlanRecommendParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.PlanAdvice;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.PlanRecord;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobPlanItem;
import com.joeableframework.ecwms.modules.locin.facade.ILocinJobPlanFacade;
import com.joeableframework.ecwms.modules.locin.facade.support.LocinJobGuard;
import com.joeableframework.ecwms.modules.locin.facade.support.LocinJobProgress;
import com.joeableframework.ecwms.modules.locin.facade.support.LocinJobPutProgress;
import com.joeableframework.ecwms.modules.locin.facade.support.LocinJobPutRecommendation;
import com.joeableframework.ecwms.modules.locin.facade.support.LocinJobPutSourceLoader;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobPlanItemService;
import com.joeableframework.ecwms.modules.locner.guard.LocnerCountGuard;
import com.joeableframework.ecwms.modules.stock.capacity.StockCapacity;
import com.joeableframework.ecwms.modules.stock.measure.StockMeasure;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class LocinJobPlanFacade implements ILocinJobPlanFacade {

    private final LocinJobGuard locinJobGuard;
    private final LocinJobProgress locinJobProgress;
    private final ILocinJobPlanItemService locinJobPlanItemService;
    private final LocinJobPlanItemConvert locinJobPlanItemConvert;
    private final LocinJobPutRecommendation locinJobPutRecommendation;
    private final LocnerCountGuard locnerCountGuard;
    private final StockCapacity stockCapacity;
    private final LocinJobPutSourceLoader locinJobPutSourceLoader;
    private final LocinJobPutProgress locinJobPutProgress;
    private final JsonMapper jsonMapper;

    @Override
    @Transactional(readOnly = true)
    public R<List<PlanRecord>> doList(String locinJobId) {
        var context = locinJobPutSourceLoader.load(locinJobGuard.requireJob(locinJobId));
        return R.ok(context.getPlans().stream().map(plan -> {
            var source = context.getSources().get(plan.getSourceStockItemId());
            var row = locinJobPlanItemConvert.toRow(plan, source, context.getOrigins().get(source.getStockOriginId()));
            row.setRuleName(jsonMapper.readTree(plan.getRuleSnapshot()).path("rule").path("ruleName").asString(null));
            return row;
        }).toList());
    }

    @Override
    @Transactional(readOnly = true)
    public R<PlanAdvice> doRecommend(PlanRecommendParam param) {
        var job = locinJobGuard.requireJob(param.getLocinJobId());
        var context = locinJobPutSourceLoader.load(job);
        var source = context.requireSource(param.getStockItemId());
        locinJobGuard.requireOwner(job, source.getShipperId());
        var rule = locinJobPutRecommendation.match(locinJobPutRecommendation.enabled(job), source);
        return R.ok(locinJobPutRecommendation.compute(context, source, stockCapacity.load(job.getWarehouseId(), Set.of(), false), rule));
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doCreate(PlanCreateParam param) {
        var job = locinJobGuard.lockJob(param.getLocinJobId());
        locinJobGuard.checkVersion(job, param.getVersion());
        var context = locinJobPutSourceLoader.load(job);
        var source = context.requireSource(param.getStockItemId());
        locinJobGuard.requireOwner(job, source.getShipperId());
        var space = stockCapacity.load(job.getWarehouseId(), Set.of(), false);
        var rule = locinJobPutRecommendation.match(locinJobPutRecommendation.enabled(job), source);
        var advice = locinJobPutRecommendation.compute(context, source, space, rule);
        var snapshot = new LinkedHashMap<String, Object>();
        snapshot.put("rule", rule);
        snapshot.put("advice", advice);
        snapshot.put("warehouseId", source.getWarehouseId());
        snapshot.put("entrusterId", source.getEntrusterId());
        snapshot.put("skuId", source.getSkuId());
        var saved = jsonMapper.writeValueAsString(snapshot);
        var act = context.act(source);
        var targets = new HashSet<String>();
        var remaining = context.unplanned(source);
        for (var line : param.getItems()) {
            locnerCountGuard.checkWrite(job.getWarehouseId(), line.getWareBinId());
            var bin = LocinJobPutRecommendation.target(job, source, line.getWareBinId(), line.getQty(), space);
            if (!targets.add(line.getWareBinId())) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "计划库位重复");
            }
            if (StrUtil.isNotBlank(source.getPalletNo()) && (targets.size() > 1 || space.getContents().stream()
                    .anyMatch(o -> source.getPalletNo().equals(o.getPalletNo()) && !bin.getWareBinId().equals(o.getWareBinId())))) {
                throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "同一实物托盘的计划库位应一致");
            }
            var amount = remaining.take(line.getQty());
            var plan = locinJobPlanItemConvert.toEntity(source);
            plan.setLocinJobId(job.getLocinJobId());
            plan.setLocinJobActItemId(act.getLocinJobActItemId());
            plan.setWareBinId(bin.getWareBinId());
            plan.setPlanWareBinCode(bin.getWareBinCode());
            plan.setPutRuleId(rule == null ? null : rule.getRuleId());
            plan.setRuleSnapshot(saved);
            plan.setPlanQty(amount.getQty());
            plan.setPlanPiece(amount.getPiece());
            plan.setPlanVolume(amount.getVolume());
            plan.setPlanGrossWeight(amount.getGross());
            plan.setPlanNetWeight(amount.getNet());
            plan.setPlanArea(amount.getArea());
            plan.setPutQty(BigDecimal.ZERO);
            if (!locinJobPlanItemService.save(plan)) {
                throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
            }
            locinJobPutProgress.updatePlanned(act, amount, false);
            remaining = remaining.subtract(amount);
        }
        // 按保存后的实际占用复核并锁定容量，校验失败时回滚全部计划。
        var current = stockCapacity.load(job.getWarehouseId(), targets, true);
        for (var line : param.getItems()) {
            LocinJobPutRecommendation.target(job, source, line.getWareBinId(), line.getQty(), current);
        }
        locinJobProgress.refresh(job);
        return R.ok();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doCancel(PlanCancelParam param) {
        var job = locinJobGuard.lockJob(param.getLocinJobId());
        locinJobGuard.checkVersion(job, param.getVersion());
        var context = locinJobPutSourceLoader.load(job);
        LocinJobPlanItem plan = context.getPlans().stream()
                .filter(p -> p.getLocinJobPlanItemId().equals(param.getLocinJobPlanItemId()))
                .filter(p -> p.getLocinStatus() == LocinStatusEnum.ASSIGNED || p.getLocinStatus() == LocinStatusEnum.STORING)
                .findFirst().orElseThrow(() -> new BusinessException(ResultCode.INVALID_RESOURCE_STATE, "计划不存在或已执行完毕"));
        var source = context.requireSource(plan.getSourceStockItemId());
        locinJobGuard.requireOwner(job, source.getShipperId());
        plan.setLocinStatus(LocinStatusEnum.VOID);
        if (!locinJobPlanItemService.updateById(plan)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        locinJobPutProgress.updatePlanned(context.act(source), StockMeasure.outstanding(plan), true);
        locinJobProgress.refresh(job);
        return R.ok();
    }
}
