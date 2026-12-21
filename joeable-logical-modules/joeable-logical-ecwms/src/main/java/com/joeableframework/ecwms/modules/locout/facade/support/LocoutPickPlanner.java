package com.joeableframework.ecwms.modules.locout.facade.support;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import com.joeableframework.ecwms.common.enums.StockStageEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.catalog.SkuCatalog;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Pack;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareBin;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareZone;
import com.joeableframework.ecwms.modules.basedata.service.IWareBinService;
import com.joeableframework.ecwms.modules.basedata.service.IWareZoneService;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.PlanSourceParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.PlanSourceRow;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.TaskPlanResult;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJob;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobTaskItem;
import com.joeableframework.ecwms.modules.rule.convert.PickRuleConvert;
import com.joeableframework.ecwms.modules.rule.convert.PickRuleItemConvert;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleSimulateParam;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.StockSample;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.RuleRow;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.RuleTrial;
import com.joeableframework.ecwms.modules.rule.engine.RuleMatch;
import com.joeableframework.ecwms.modules.rule.engine.Scenario;
import com.joeableframework.ecwms.modules.rule.engine.pick.PickRuleEngine;
import com.joeableframework.ecwms.modules.rule.service.IPickRuleItemService;
import com.joeableframework.ecwms.modules.rule.service.IPickRuleService;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockOrigin;
import com.joeableframework.ecwms.modules.stock.ledger.StockLedger;
import com.joeableframework.ecwms.modules.stock.measure.StockMeasure;
import com.joeableframework.ecwms.modules.stock.service.IStockItemService;
import com.joeableframework.ecwms.modules.stock.service.IStockOriginService;
import com.joeableframework.security.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 从真实库存构造与规则试算相同的候选。批量预览只在本次请求内扣除前序成功任务。 */
@Component
@RequiredArgsConstructor
public class LocoutPickPlanner {

    private final IPickRuleService pickRuleService;
    private final IPickRuleItemService pickRuleItemService;
    private final PickRuleConvert pickRuleConvert;
    private final PickRuleItemConvert pickRuleItemConvert;
    private final PickRuleEngine pickRuleEngine;
    private final JsonMapper jsonMapper;
    private final IStockItemService stockItemService;
    private final IStockOriginService stockOriginService;
    private final IWareZoneService wareZoneService;
    private final IWareBinService wareBinService;
    private final SkuCatalog skuCatalog;
    private final StockLedger stockLedger;

    @Value
    public static class Plan {
        RuleRow rule;
        Map<String, StockItem> stocks;
        TaskPlanResult result;
    }

    @Value
    public static class Projection {
        BigDecimal qty;
        long writes;

        public Projection plus(Projection next) {
            return new Projection(qty.add(next.qty), writes + next.writes);
        }
    }

    private RuleRow match(LocoutJob job, LocoutJobTaskItem task) {
        var enabled = pickRuleService.listEnabled(job.getWarehouseId()).stream().map(pickRuleConvert::toRow).toList();
        var rule = RuleMatch.select(enabled, job.getWarehouseId(), job.getEntrusterId(), task.getSkuId(), null)
                .orElseGet(RuleRow::new);
        if (rule.getRuleId() == null) {
            rule.setItems(List.of());
        } else {
            rule.setItems(pickRuleItemService.listByRuleId(rule.getRuleId()).stream()
                    .map(step -> pickRuleItemConvert.toStep(step, jsonMapper.readValue(step.getRuleParams(),
                            new TypeReference<Map<String, Object>>() { }))).toList());
        }
        return rule;
    }

    public Plan compute(LocoutJob job, LocoutJobTaskItem task, BigDecimal required, LocalDate businessDate,
                 Map<String, Projection> earlier, List<PlanSourceParam> manual, boolean replace) {
        var rule = match(job, task);
        var user = SecurityUtil.requireLoginUser();
        var stocks = stockItemService.list(Wrappers.<StockItem>lambdaQuery()
                        .eq(StockItem::getWarehouseId, job.getWarehouseId())
                        .eq(StockItem::getEntrusterId, task.getEntrusterId())
                        .eq(StockItem::getShipperId, task.getShipperId())
                        .eq(StockItem::getSkuId, task.getSkuId())
                        .eq(StockItem::getStockStage, StockStageEnum.STORED)
                        .eq(StockItem::getQtyUnit, task.getQtyUnit())
                        .eq(StockItem::getQcStatus, QcStatusEnum.NORMAL)
                        .gt(StockItem::getStockQty, BigDecimal.ZERO))
                .stream().filter(row -> DataAccessScope.visible(user, row.getSysOrgCode(), row.getCreateId()))
                .collect(Collectors.toMap(StockItem::getStockItemId, Function.identity()));
        var origins = stockOriginService.listByIds(stocks.values().stream().map(StockItem::getStockOriginId).distinct().toList())
                .stream().collect(Collectors.toMap(StockOrigin::getStockOriginId, Function.identity()));
        var bins = wareBinService.listByIds(stocks.values().stream().map(StockItem::getWareBinId).distinct().toList())
                .stream().collect(Collectors.toMap(WareBin::getWareBinId, Function.identity()));
        var zones = wareZoneService.listByIds(bins.values().stream().map(WareBin::getWareZoneId).distinct().toList())
                .stream().collect(Collectors.toMap(WareZone::getWareZoneId, Function.identity()));
        var samples = new ArrayList<StockSample>();
        for (var stock : stocks.values()) {
            var origin = origins.get(stock.getStockOriginId());
            if (origin == null || !job.getWarehouseId().equals(origin.getWarehouseId())
                    || !task.getShipperId().equals(origin.getShipperId()) || !task.getSkuId().equals(origin.getSkuId())
                    || !task.getEntrusterId().equals(origin.getEntrusterId())
                    || task.getExpiryDate() != null && !task.getExpiryDate().equals(origin.getExpiryDate())) {
                continue;
            }
            samples.add(sample(stock, origin, earlier.containsKey(stock.getStockItemId()) ? earlier.get(stock.getStockItemId()).getQty() : BigDecimal.ZERO));
        }
        var request = request(job, task, required);
        request.setStocks(samples);
        var pack = new Pack();
        var snapshot = skuCatalog.readPack(task.getPackSnapshot());
        pack.setOuterQty(snapshot.getOuterQty());
        pack.setPalletQty(snapshot.getPalletQty());
        var trial = pickRuleEngine.compute(new Scenario(rule, request, null, pack, bins, zones, Map.of(), businessDate));
        var result = describe(job, task);
        result.setRuleName(rule.getRuleName());
        result.setManual(replace || rule.getRuleId() == null);
        var eligible = new LinkedHashMap<String, PlanSourceRow>();
        for (var candidate : trial.getCandidates()) {
            if ("ELIGIBLE".equals(candidate.getReason())) {
                var stock = stocks.get(candidate.getKey());
                var origin = origins.get(stock.getStockOriginId());
                var row = new PlanSourceRow();
                row.setStockItemId(stock.getStockItemId());
                row.setStockOriginId(stock.getStockOriginId());
                row.setWareBinCode(candidate.getBin());
                row.setBatchNo(origin.getBatchNo());
                row.setPalletNo(stock.getPalletNo());
                row.setReceiveTime(origin.getReceiveTime());
                row.setExpiryDate(origin.getExpiryDate());
                row.setAvailableQty(candidate.getAvailable());
                eligible.put(candidate.getKey(), row);
            }
        }
        if (result.getManual()) {
            allocateManual(result, required, eligible, manual);
        } else {
            if (manual != null && !manual.isEmpty()) {
                throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "已有拣货规则，请按规则重新预览");
            }
            allocateRule(result, trial, eligible);
        }
        if (result.getSuccess()) {
            // 每个成功任务对同一库存只占用一次，预览将前序任务的数量和版本递增一并计入。
            var amounts = result.getSources().stream().map(source -> {
                var row = stocks.get(source.getStockItemId());
                var prior = earlier.get(row.getStockItemId());
                long version = row.getVersion() + (prior == null ? 0 : prior.getWrites());
                return List.of(row.getStockItemId(), version, source.getAvailableQty().stripTrailingZeros(),
                        source.getQty().stripTrailingZeros());
            }).toList();
            result.setFingerprint(stockLedger.hash(List.of(task.getLocoutJobTaskItemId(), task.getVersion(), rule, amounts)));
        }
        return new Plan(rule, stocks, result);
    }

    public static TaskPlanResult describe(LocoutJob job, LocoutJobTaskItem task) {
        var result = new TaskPlanResult();
        result.setLocoutJobTaskItemId(task.getLocoutJobTaskItemId());
        result.setLocoutJobNo(job.getLocoutJobNo());
        result.setSkuCode(task.getSkuCode());
        result.setTaskQty(task.getTaskQty());
        result.setQtyUnit(task.getQtyUnit());
        result.setVersion(task.getVersion());
        return result;
    }

    static void allocateManual(TaskPlanResult result, BigDecimal required, Map<String, PlanSourceRow> eligible,
                               List<PlanSourceParam> selected) {
        var rows = new ArrayList<PlanSourceRow>();
        BigDecimal total = BigDecimal.ZERO;
        if (selected != null) {
            for (var source : selected) {
                var row = eligible.get(source.getStockItemId());
                if (row == null || row.getQty() != null || source.getQty().compareTo(row.getAvailableQty()) > 0) {
                    throw new BusinessException(ResultCode.INVALID_ARGUMENT, "所选库存重复、数量不足或不符合拣货条件");
                }
                row.setQty(source.getQty());
                row.setMode("MANUAL");
                total = total.add(source.getQty());
                rows.add(row);
            }
        }
        if (total.compareTo(required) > 0) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "手工分配超出需求数量");
        }
        result.setRemaining(required.subtract(total));
        result.setSuccess(result.getRemaining().signum() == 0);
        if (result.getSuccess()) {
            result.setSources(rows);
        } else {
            result.setSources(List.copyOf(eligible.values()));
            var free = eligible.values().stream().map(PlanSourceRow::getAvailableQty).reduce(BigDecimal.ZERO, BigDecimal::add);
            if (free.compareTo(required) < 0) {
                result.setRemaining(required.subtract(free));
                result.setMessage("库存不足");
            } else {
                result.setMessage("请选择足量的合规库存");
            }
        }
    }

    static void allocateRule(TaskPlanResult result, RuleTrial trial, Map<String, PlanSourceRow> eligible) {
        result.setRemaining(trial.getRemaining());
        result.setSuccess(trial.getRemaining().signum() == 0);
        if (!result.getSuccess()) {
            result.setMessage("库存不足");
            result.setSources(List.of());
            return;
        }
        var rows = new ArrayList<PlanSourceRow>();
        for (var allocation : trial.getAllocations()) {
            var row = eligible.get(allocation.getKey());
            if (row.getQty() == null) {
                row.setQty(allocation.getQty());
                row.setMode(allocation.getMode());
                rows.add(row);
            } else {
                row.setQty(row.getQty().add(allocation.getQty()));
                row.setMode("MIXED");
            }
        }
        result.setSources(rows);
    }

    private RuleSimulateParam request(LocoutJob job, LocoutJobTaskItem task, BigDecimal required) {
        var request = new RuleSimulateParam();
        request.setWarehouseId(job.getWarehouseId());
        request.setEntrusterId(task.getEntrusterId());
        request.setShipperId(task.getShipperId());
        request.setSkuId(task.getSkuId());
        request.setPackId(task.getPackId());
        request.setPalletNo(task.getPalletNo());
        request.setSupplierId(task.getSupplierId());
        request.setBatchNo(task.getBatchNo());
        request.setProductionDate(task.getProductionDate());
        request.setCountryCode(task.getCountryCode());
        request.setBonded(job.getBonded());
        request.setQcStatus(task.getQcStatus());
        request.setQty(required);
        request.setPiece(task.getTaskPiece());
        request.setNet(task.getTaskNetWeight());
        request.setGross(task.getTaskGrossWeight());
        request.setVolume(task.getTaskVolume());
        return request;
    }

    private StockSample sample(StockItem stock, StockOrigin origin, BigDecimal prior) {
        var row = new StockSample();
        row.setSource(stock.getStockItemId());
        row.setWareBinId(stock.getWareBinId());
        row.setEntrusterId(stock.getEntrusterId());
        row.setShipperId(stock.getShipperId());
        row.setSkuId(stock.getSkuId());
        row.setPackId(origin.getPackId());
        row.setSupplierId(origin.getSupplierId());
        row.setBatchNo(origin.getBatchNo());
        row.setProductionDate(origin.getProductionDate());
        row.setPalletNo(stock.getPalletNo());
        row.setCountryCode(origin.getCountryCode());
        row.setBonded(origin.getBonded());
        row.setQcStatus(stock.getQcStatus());
        row.setStockStage(stock.getStockStage());
        row.setReceiveTime(origin.getReceiveTime());
        row.setExpiryDate(origin.getExpiryDate());
        row.setExpiryType(origin.getExpiryType());
        row.setExpiryDays(origin.getExpiryDays());
        row.setQty(stock.getStockQty());
        row.setUsedQty(stock.getUsedQty().add(prior));
        row.setFrozenQty(stock.getFrozenQty());
        var free = row.getQty().subtract(row.getUsedQty()).subtract(row.getFrozenQty());
        if (free.signum() > 0) {
            var amount = StockMeasure.remaining(stock).take(free);
            row.setVolume(amount.getVolume());
            row.setPiece(amount.getPiece());
            row.setGross(amount.getGross());
            row.setNet(amount.getNet());
            // 只有原包装快照、实物件数及件数单位一致且本行没有拆占时才标识整包装。
            if (free.compareTo(stock.getStockQty()) == 0 && amount.getPiece() != null && amount.getPiece().signum() > 0
                    && amount.getPiece().stripTrailingZeros().scale() <= 0 && amount.getPiece().compareTo(BigDecimal.valueOf(Integer.MAX_VALUE)) <= 0
                    && origin.getPackSnapshot() != null && stock.getPieceUnit() != null) {
                var pack = skuCatalog.readPack(origin.getPackSnapshot());
                if (stock.getPalletNo() != null && stock.getPieceUnit().equals(pack.getPalletUnit())
                        && pack.getPalletQty() != null && pack.getPalletQty().multiply(amount.getPiece()).compareTo(free) == 0) {
                    row.setPalletQty(pack.getPalletQty());
                    row.setPallets(amount.getPiece().intValueExact());
                } else if (stock.getPieceUnit().equals(pack.getOuterUnit()) && pack.getOuterQty() != null
                        && pack.getOuterQty().multiply(amount.getPiece()).compareTo(free) == 0) {
                    row.setCartonQty(pack.getOuterQty());
                    row.setCartons(amount.getPiece().intValueExact());
                }
            }
        }
        return row;
    }
}
