package com.joeableframework.ecwms.modules.locin.facade.support;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Sku;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareBin;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.PlanAdvice;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJob;
import com.joeableframework.ecwms.modules.rule.convert.PutRuleConvert;
import com.joeableframework.ecwms.modules.rule.convert.PutRuleItemConvert;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleSimulateParam;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.RuleRow;
import com.joeableframework.ecwms.modules.rule.engine.RuleMatch;
import com.joeableframework.ecwms.modules.rule.engine.Scenario;
import com.joeableframework.ecwms.modules.rule.engine.put.PutRuleEngine;
import com.joeableframework.ecwms.modules.rule.service.IPutRuleItemService;
import com.joeableframework.ecwms.modules.rule.service.IPutRuleService;
import com.joeableframework.ecwms.modules.stock.capacity.StockCapacity;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** 使用收货时的商品计量快照，仓库与库位使用当前资料。 */
@Component
@RequiredArgsConstructor
public class LocinJobPutRecommendation {

    private final IPutRuleService putRuleService;
    private final IPutRuleItemService putRuleItemService;
    private final PutRuleConvert putRuleConvert;
    private final PutRuleItemConvert putRuleItemConvert;
    private final JsonMapper jsonMapper;
    private final PutRuleEngine putRuleEngine;

    public List<RuleRow> enabled(LocinJob job) {
        return putRuleService.listEnabled(job.getWarehouseId()).stream().map(putRuleConvert::toRow).toList();
    }

    public RuleRow match(List<RuleRow> enabled, StockItem source) {
        var rule = RuleMatch.select(enabled, source.getWarehouseId(), source.getEntrusterId(), source.getSkuId(), null)
                .orElse(null);
        if (rule != null && rule.getItems() == null) {
            rule.setItems(putRuleItemService.listByRuleId(rule.getRuleId()).stream()
                    .map(step -> putRuleItemConvert.toStep(step, jsonMapper.readValue(step.getRuleParams(),
                            new TypeReference<Map<String, Object>>() { }))).toList());
        }
        return rule;
    }

    public PlanAdvice compute(LocinJobPutSourceLoader.Context context, StockItem source, StockCapacity.Space space, RuleRow rule) {
        var amount = context.unplanned(source);
        var advice = new PlanAdvice();
        advice.setQty(amount.getQty());
        if (rule == null || amount.getQty().signum() <= 0) {
            advice.setAllocations(List.of());
            advice.setRemaining(amount.getQty());
            return advice;
        }
        var origin = context.getOrigins().get(source.getStockOriginId());
        var sku = new Sku();
        sku.setQtyUnit(source.getQtyUnit());
        sku.setAreaUnit(source.getAreaUnit());
        sku.setWeightUnit(source.getWeightUnit());
        sku.setVolumeUnit(source.getVolumeUnit());
        sku.setConvertedArea(origin.getConvertedArea());
        sku.setConvertedVolume(origin.getConvertedVolume());
        sku.setConvertedGrossWeight(origin.getConvertedGrossWeight());

        var request = request(context.getJob(), source);
        request.setEntrusterId(source.getEntrusterId());
        request.setShipperId(source.getShipperId());
        request.setSkuId(source.getSkuId());
        request.setPackId(origin.getPackId());
        request.setPalletNo(source.getPalletNo());
        request.setSupplierId(origin.getSupplierId());
        request.setBatchNo(origin.getBatchNo());
        request.setProductionDate(origin.getProductionDate());
        request.setOccupancies(space.getContents());
        request.setQty(amount.getQty());
        request.setArea(amount.getArea());
        request.setVolume(amount.getVolume());
        request.setGross(amount.getGross());
        var trial = putRuleEngine.compute(new Scenario(rule, request, sku, null, space.getBins(), space.getZones(),
                space.getUnits(), origin.getReceiveTime().toLocalDate()));
        advice.setRuleName(rule.getRuleName());
        advice.setAllocations(trial.getAllocations());
        advice.setRemaining(trial.getRemaining());
        return advice;
    }

    /** 只重用强制筛选。指定库区、混放等偏好不得阻止上架至其他合规库位。 */
    public static WareBin target(LocinJob job, StockItem source, String binId, BigDecimal qty, StockCapacity.Space space) {
        if (qty.stripTrailingZeros().scale() > space.precision(source)) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "上架数量超出商品主单位精度");
        }
        var bin = space.getBins().get(binId);
        var scenario = new Scenario(null, request(job, source), null, null, space.getBins(), space.getZones(),
                space.getUnits(), null);
        var excluded = scenario.excludeLocation(bin, List.of(), true);
        if (excluded != null) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, switch (excluded) {
                case "BONDED" -> "库区的保税属性与作业不符";
                case "PURPOSE" -> "正品仅可进入存储区或拣货区，残次品仅可进入不良品区或隔离区";
                case "DISABLED" -> "目标库区或库位已停用";
                default -> "目标库位不属于当前仓库";
            });
        }
        return bin;
    }

    private static RuleSimulateParam request(LocinJob job, StockItem source) {
        var request = new RuleSimulateParam();
        request.setWarehouseId(job.getWarehouseId());
        request.setBonded(job.getBonded());
        request.setQcStatus(source.getQcStatus());
        return request;
    }
}
