package com.joeableframework.ecwms.modules.rule.engine.put;

import cn.hutool.core.util.StrUtil;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.RuleCodeEnum;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Unit;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareBin;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.BinOccupancy;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleSimulateParam;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleStepParam;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.RuleTrial;
import com.joeableframework.ecwms.modules.rule.engine.Rank;
import com.joeableframework.ecwms.modules.rule.engine.Scenario;
import com.joeableframework.ecwms.modules.rule.engine.TrialReport;
import lombok.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 每个上限均须满足。占用量已按目标库位的计量单位汇总，比较时换回商品单位。 */
@Component
public class PutRuleEngine {

    @Value
    private static class Choice {
        WareBin bin;
        BigDecimal available;
        Rank rank;
    }

    public RuleTrial compute(Scenario scenario) {
        var request = scenario.getRequest();
        var report = new TrialReport(request.getQty());
        report.snapshot(scenario.getRule());
        var steps = scenario.active();
        var rows = Objects.requireNonNullElse(request.getOccupancies(), List.<BinOccupancy>of());
        var used = rows.stream().collect(Collectors.groupingBy(BinOccupancy::getWareBinId));
        var pallets = new HashMap<String, String>();
        for (var row : rows) {
            if (!scenario.getBins().containsKey(row.getWareBinId())) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "库位占用不属于该仓库");
            }
            if (StrUtil.isNotBlank(row.getPalletNo())) {
                String previous = pallets.putIfAbsent(row.getPalletNo(), row.getWareBinId());
                if (previous != null && !previous.equals(row.getWareBinId())) {
                    throw new BusinessException(ResultCode.INVALID_ARGUMENT, "同一托盘不能存放在不同库位");
                }
            }
        }
        var choices = new ArrayList<Choice>();
        for (var bin : scenario.getBins().values()) {
            List<BinOccupancy> contents = used.getOrDefault(bin.getWareBinId(), List.of());
            String reason = scenario.excludeLocation(bin, steps, true);
            if (reason == null && pallets.containsKey(request.getPalletNo())
                    && !pallets.get(request.getPalletNo()).equals(bin.getWareBinId())) {
                reason = "PALLET";
            }
            if (reason == null) {
                reason = excludeContents(steps, request, contents);
            }
            var free = new HashMap<String, BigDecimal>();
            if (reason == null) {
                reason = capacity(scenario, bin, contents, free);
            }
            if (reason != null) {
                report.reject(bin.getWareBinId(), bin.getWareBinCode(), reason);
                continue;
            }
            BigDecimal available = free.get("AVAILABLE");
            var rank = rank(steps, request, bin, contents, free);
            choices.add(new Choice(bin, available, rank));
        }
        choices.sort(Comparator.comparing(Choice::getRank).thenComparing(c -> c.getBin().getWareBinCode()));
        for (var choice : choices) {
            var bin = choice.getBin();
            report.accept(bin.getWareBinId(), bin.getWareBinCode(), choice.getAvailable(), choice.getRank().details());
            if (report.getRemaining().signum() > 0) {
                report.allocate(bin.getWareBinId(), bin.getWareBinCode(), choice.getAvailable().min(report.getRemaining()),
                        StrUtil.isBlank(request.getPalletNo()) ? "QUANTITY" : "PALLET", choice.getRank());
            }
        }
        return report.result();
    }

    private String excludeContents(List<RuleStepParam> steps, RuleSimulateParam input, List<BinOccupancy> contents) {
        for (var step : steps) {
            if (step.getRuleCode() == RuleCodeEnum.EMPTY && !contents.isEmpty()) {
                return "EMPTY";
            }
            if (step.getRuleCode() == RuleCodeEnum.MIXING) {
                for (Object attr : (List<?>) step.getRuleParams().get("attributes")) {
                    if (contents.stream().anyMatch(row -> !same(attr.toString(), input, row))) {
                        return "MIXING";
                    }
                }
            }
        }
        return null;
    }

    private boolean same(String attribute, RuleSimulateParam a, BinOccupancy b) {
        return switch (attribute) {
            case "ENTRUSTER" -> Objects.equals(a.getEntrusterId(), b.getEntrusterId());
            case "SHIPPER" -> Objects.equals(a.getShipperId(), b.getShipperId());
            case "PRODUCT" -> Objects.equals(a.getSkuId(), b.getSkuId());
            case "PACK" -> a.getPackId() != null && a.getPackId().equals(b.getPackId());
            case "BATCH" -> Objects.equals(a.getSkuId(), b.getSkuId()) && StrUtil.isNotBlank(a.getBatchNo())
                    && a.getBatchNo().equals(b.getBatchNo());
            case "PRODUCTION" -> a.getProductionDate() != null && a.getProductionDate().equals(b.getProductionDate());
            case "SUPPLIER" -> StrUtil.isNotBlank(a.getSupplierId()) && a.getSupplierId().equals(b.getSupplierId());
            default -> false;
        };
    }

    private Rank rank(List<RuleStepParam> steps, RuleSimulateParam request, WareBin bin,
                      List<BinOccupancy> contents, Map<String, BigDecimal> free) {
        Rank rank = new Rank();
        for (var step : steps) {
            switch (step.getRuleCode()) {
                case ZONE -> rank.zone(step, bin);
                case PRODUCT, BATCH, PACK, PRODUCTION -> rank.prefer(step, contents.stream()
                        .anyMatch(row -> same(step.getRuleCode().name(), request, row)));
                case VACANT -> rank.prefer(step, contents.isEmpty());
                case SEQUENCE -> rank.order(step, bin.getPutOrder(), String.valueOf(bin.getPutOrder()));
                case CAPACITY -> {
                    var value = free.get(step.getRuleParams().get("dimension"));
                    rank.order(step, value, value == null ? null : value.stripTrailingZeros().toPlainString());
                }
                default -> { /* 筛选已完成 */ }
            }
        }
        return rank;
    }

    private String capacity(Scenario scenario, WareBin bin, List<BinOccupancy> rows, Map<String, BigDecimal> free) {
        var request = scenario.getRequest();
        var sku = scenario.getSku();
        BigDecimal qty = request.getQty();
        var qtyUnit = scenario.getUnits().get(sku.getQtyUnit());
        int scale = qtyUnit == null || qtyUnit.getDecimalPlaces() == null ? 6 : qtyUnit.getDecimalPlaces();
        BigDecimal available = qty;
        for (String dimension : List.of("QUANTITY", "AREA", "VOLUME", "GROSS")) {
            BigDecimal limit;
            BigDecimal required;
            Function<BinOccupancy, BigDecimal> occupancy;
            String source;
            String target;
            switch (dimension) {
                case "QUANTITY" -> {
                    limit = bin.getMaxQty();
                    required = qty;
                    occupancy = BinOccupancy::getQty;
                    source = bin.getQtyUnit();
                    target = sku.getQtyUnit();
                }
                case "AREA" -> {
                    limit = bin.getMaxArea();
                    required = total(request.getArea(), sku.getConvertedArea(), qty);
                    occupancy = BinOccupancy::getArea;
                    source = bin.getAreaUnit();
                    target = sku.getAreaUnit();
                }
                case "VOLUME" -> {
                    limit = bin.getMaxVolume();
                    required = total(request.getVolume(), sku.getConvertedVolume(), qty);
                    occupancy = BinOccupancy::getVolume;
                    source = bin.getVolumeUnit();
                    target = sku.getVolumeUnit();
                }
                default -> {
                    limit = bin.getMaxWeight();
                    required = total(request.getGross(), sku.getConvertedGrossWeight(), qty);
                    occupancy = BinOccupancy::getGross;
                    source = bin.getWeightUnit();
                    target = sku.getWeightUnit();
                }
            }
            if (limit == null) {
                continue;
            }
            if (limit.signum() == 0) {
                return "CAPACITY";
            }
            if (required == null || required.signum() <= 0 || rows.stream().anyMatch(r -> occupancy.apply(r) == null)) {
                return "MEASURE";
            }
            BigDecimal balance = limit.subtract(rows.stream().map(occupancy).reduce(BigDecimal.ZERO, BigDecimal::add));
            var remaining = convert(scenario.getUnits(), source, target, balance, RoundingMode.FLOOR);
            if (remaining == null) {
                return "UNIT";
            }
            free.put(dimension, remaining);
            available = available.min(remaining.multiply(qty).divide(required, scale, RoundingMode.FLOOR));
        }
        if (bin.getMaxPalletQty() != null) {
            var occupied = rows.stream().map(BinOccupancy::getPalletNo).filter(StrUtil::isNotBlank).collect(Collectors.toSet());
            var slots = bin.getMaxPalletQty().subtract(BigDecimal.valueOf(occupied.size()));
            free.put("PALLET", slots);
            if (StrUtil.isNotBlank(request.getPalletNo()) && !occupied.contains(request.getPalletNo())
                    && slots.compareTo(BigDecimal.ONE) < 0) {
                return "PALLET";
            }
        }
        if (available.signum() <= 0) {
            return "CAPACITY";
        }
        if (StrUtil.isNotBlank(request.getPalletNo()) && available.compareTo(qty) < 0) {
            return "PALLET";
        }
        free.put("AVAILABLE", available);
        return null;
    }

    private BigDecimal total(BigDecimal measured, BigDecimal perUnit, BigDecimal qty) {
        return measured != null || perUnit == null ? measured : perUnit.multiply(qty);
    }

    /** 推荐的可用容量向下取整，已占用量折算向上取整，防止跨单位超配。 */
    public static BigDecimal convert(Map<String, Unit> units, String from, String to, BigDecimal value, RoundingMode rounding) {
        if (from == null || to == null) {
            return null;
        }
        Unit a = units.get(from);
        Unit b = units.get(to);
        if (from.equals(to)) {
            return a == null ? null : value;
        }
        if (a == null || b == null || a.getUnitType() != b.getUnitType() || a.getConversionRate() == null
                || b.getConversionRate() == null || b.getConversionRate().signum() <= 0
                || !Objects.requireNonNullElse(a.getBaseUnitId(), a.getUnitId())
                .equals(Objects.requireNonNullElse(b.getBaseUnitId(), b.getUnitId()))) {
            return null;
        }
        return value.multiply(a.getConversionRate()).divide(b.getConversionRate(), 18, rounding);
    }
}
