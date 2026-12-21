package com.joeableframework.ecwms.modules.rule.engine.pick;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.ExpiryTypeEnum;
import com.joeableframework.ecwms.common.enums.MeasureDimensionEnum;
import com.joeableframework.ecwms.common.enums.MissingExpiryPolicyEnum;
import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import com.joeableframework.ecwms.common.enums.RuleCodeEnum;
import com.joeableframework.ecwms.common.enums.StockStageEnum;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareBin;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleSimulateParam;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleStepParam;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.StockSample;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.RuleTrial;
import com.joeableframework.ecwms.modules.rule.engine.Rank;
import com.joeableframework.ecwms.modules.rule.engine.Scenario;
import com.joeableframework.ecwms.modules.rule.engine.TrialReport;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** 只读取来源快照。未提供实际整托、整箱数时按拆零处理。 */
@Component
public class PickRuleEngine {

    @RequiredArgsConstructor
    private static class Source {
        final StockSample stock;
        final WareBin bin;
        final LocalDate expiry;
        final BigDecimal carton;
        final BigDecimal pallet;
        BigDecimal available;
        BigDecimal boxed;
        BigDecimal loaded;
    }

    @Value
    private static class Draw {
        Source source;
        Rank rank;
        String mode;
        BigDecimal qty;
    }

    public RuleTrial compute(Scenario scene) {
        var input = scene.getRequest();
        var steps = scene.active();
        var report = new TrialReport(input.getQty());
        report.snapshot(scene.getRule());
        var sources = new ArrayList<Source>();
        var ids = new HashSet<String>();
        var totals = new HashMap<String, BigDecimal>();
        for (var stock : Objects.requireNonNullElse(input.getStocks(), List.<StockSample>of())) {
            if (!ids.add(stock.getSource())) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "库存来源行标识重复");
            }
            var bin = scene.getBins().get(stock.getWareBinId());
            var expiry = expiry(stock);
            BigDecimal free = stock.getQty().subtract(stock.getUsedQty()).subtract(stock.getFrozenQty());
            String reason = exclude(scene, stock, bin, expiry, steps);
            if (reason == null && free.signum() <= 0) {
                reason = "AVAILABLE";
            }
            if (reason != null) {
                report.reject(stock.getSource(), bin == null ? null : bin.getWareBinCode(), reason);
                continue;
            }
            BigDecimal carton = stock.getCartonQty() != null ? stock.getCartonQty() : scene.getPack().getOuterQty();
            BigDecimal pallet = stock.getPalletQty() != null ? stock.getPalletQty() : scene.getPack().getPalletQty();
            var candidate = new Source(stock, bin, expiry, carton, pallet);
            candidate.available = free;
            candidate.boxed = sealed(stock.getCartons(), carton);
            candidate.loaded = sealed(stock.getPallets(), pallet);
            if (candidate.boxed.add(candidate.loaded).compareTo(free) > 0) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "完整包装数量超过可用量");
            }
            totals.merge(stock.getWareBinId(), free, BigDecimal::add);
            sources.add(candidate);
        }
        allocate(steps, input, sources, totals, report);
        return report.result();
    }

    private BigDecimal sealed(Integer count, BigDecimal unit) {
        if (count == null || count == 0) {
            return BigDecimal.ZERO;
        }
        if (unit == null || unit.signum() <= 0) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "缺少整托或整箱包装倍率");
        }
        return unit.multiply(BigDecimal.valueOf(count));
    }

    private LocalDate expiry(StockSample row) {
        if (row.getExpiryDate() != null || row.getExpiryType() == null || row.getExpiryDays() == null) {
            return row.getExpiryDate();
        }
        var start = row.getExpiryType() == ExpiryTypeEnum.PRODUCTION
                ? row.getProductionDate() : row.getReceiveTime().toLocalDate();
        return start == null ? null : start.plusDays(row.getExpiryDays());
    }

    private String exclude(Scenario scene, StockSample row, WareBin bin, LocalDate date, List<RuleStepParam> steps) {
        var input = scene.getRequest();
        if (!input.getEntrusterId().equals(row.getEntrusterId()) || !input.getShipperId().equals(row.getShipperId())
                || !input.getSkuId().equals(row.getSkuId())) {
            return "OWNERSHIP";
        }
        if (row.getStockStage() != StockStageEnum.STORED || row.getQcStatus() != QcStatusEnum.NORMAL
                || input.getQcStatus() != QcStatusEnum.NORMAL) {
            return "STAGE";
        }
        if (!input.getBonded().equals(row.getBonded())) {
            return "BONDED";
        }
        if (different(input.getBatchNo(), row.getBatchNo()) || different(input.getPalletNo(), row.getPalletNo())
                || different(input.getCountryCode(), row.getCountryCode()) || different(input.getSupplierId(), row.getSupplierId())
                || different(input.getProductionDate(), row.getProductionDate()) || different(input.getPackId(), row.getPackId())) {
            return "SPECIFIED";
        }
        if (date != null && date.isBefore(scene.getBusinessDate())) {
            return "EXPIRED";
        }
        for (var step : steps) {
            if (date == null && step.getMissingExpiryPolicy() == MissingExpiryPolicyEnum.REJECT) {
                return "MISSING";
            }
            if (step.getRuleCode() == RuleCodeEnum.EXACT && step.getMeasureDimension() != MeasureDimensionEnum.QUANTITY
                    && (demand(input, step.getMeasureDimension()) == null || measured(row, step.getMeasureDimension()) == null)) {
                return "MEASURE";
            }
        }
        return scene.excludeLocation(bin, steps, false);
    }

    private boolean different(Object required, Object actual) {
        return required != null && !required.equals(actual);
    }

    private BigDecimal demand(RuleSimulateParam input, MeasureDimensionEnum dimension) {
        return switch (dimension) {
            case QUANTITY -> input.getQty();
            case PIECE -> input.getPiece();
            case NET -> input.getNet();
            case GROSS -> input.getGross();
            case VOLUME -> input.getVolume();
        };
    }

    private BigDecimal measured(StockSample row, MeasureDimensionEnum dimension) {
        return switch (dimension) {
            case QUANTITY -> row.getQty();
            case PIECE -> row.getPiece();
            case NET -> row.getNet();
            case GROSS -> row.getGross();
            case VOLUME -> row.getVolume();
        };
    }

    private void allocate(List<RuleStepParam> steps, RuleSimulateParam input, List<Source> sources,
                          Map<String, BigDecimal> totals, TrialReport report) {
        var dimension = steps.stream().map(RuleStepParam::getMeasureDimension)
                .filter(Objects::nonNull).findFirst().orElse(MeasureDimensionEnum.QUANTITY);
        BigDecimal target = demand(input, dimension);
        boolean first = true;
        var comparator = Comparator.comparing(Draw::getRank).thenComparing(d -> d.source.bin.getWareBinCode())
                .thenComparing(d -> d.source.stock.getSource());
        while (report.getRemaining().signum() > 0 && !sources.isEmpty()) {
            Draw best = null;
            for (var source : sources) {
                var sum = totals.get(source.bin.getWareBinId());
                Draw draw = suggest(steps, source, report.getRemaining(), target, sum);
                if (first) {
                    report.accept(source.stock.getSource(), source.bin.getWareBinCode(), source.available, draw.rank.details());
                }
                if (best == null || comparator.compare(draw, best) < 0) {
                    best = draw;
                }
            }
            first = false;
            var chosen = best.source;
            report.allocate(chosen.stock.getSource(), chosen.bin.getWareBinCode(), best.qty, best.mode, best.rank);
            totals.merge(chosen.bin.getWareBinId(), best.qty.negate(), BigDecimal::add);
            chosen.available = chosen.available.subtract(best.qty);
            if ("CARTON".equals(best.mode)) {
                chosen.boxed = chosen.boxed.subtract(best.qty);
            } else if ("PALLET".equals(best.mode)) {
                chosen.loaded = chosen.loaded.subtract(best.qty);
            }
            if (chosen.available.signum() == 0) {
                sources.remove(chosen);
            }
            // 部分拆取后无剩余实测值，不能推断非主单位维度的精确匹配。
            if (dimension == MeasureDimensionEnum.QUANTITY) {
                target = report.getRemaining();
            } else if (target != null) {
                target = chosen.available.signum() == 0 ? target.subtract(measured(chosen.stock, dimension)) : null;
            }
        }
    }

    private Draw suggest(List<RuleStepParam> steps, Source source, BigDecimal remaining, BigDecimal target, BigDecimal sum) {
        var row = source.stock;
        var rank = new Rank();
        var loose = source.available.subtract(source.boxed).subtract(source.loaded);
        BigDecimal amount = null;
        String mode = "LOOSE";
        for (var step : steps) {
            switch (step.getRuleCode()) {
                case ZONE -> rank.zone(step, source.bin);
                case RECEIPT -> rank.time(step, row.getReceiveTime());
                case EXPIRY -> rank.date(step, source.expiry);
                case PRODUCTION -> rank.date(step, row.getProductionDate());
                case SEQUENCE -> rank.order(step, source.bin.getPickOrder(), String.valueOf(source.bin.getPickOrder()));
                case EXACT -> {
                    var dimension = step.getMeasureDimension();
                    var value = dimension == MeasureDimensionEnum.QUANTITY ? source.available : measured(row, dimension);
                    rank.prefer(step, target != null && target.compareTo(value) == 0);
                }
                case CONCENTRATE -> {
                    rank.prefer(step, sum.compareTo(remaining) >= 0);
                    rank.more(step, sum);
                }
                case CARTON, PALLET, LOOSE -> {
                    BigDecimal part = switch (step.getRuleCode()) {
                        case CARTON -> whole(remaining, source.boxed, source.carton);
                        case PALLET -> whole(remaining, source.loaded, source.pallet);
                        default -> remaining.min(loose);
                    };
                    boolean pick = amount == null && part.signum() > 0;
                    rank.prefer(step, pick);
                    if (pick) {
                        amount = part;
                        mode = step.getRuleCode().name();
                    }
                }
                default -> { /* 已执行筛选 */ }
            }
        }
        return new Draw(source, rank, mode, amount == null ? remaining.min(source.available) : amount);
    }

    private BigDecimal whole(BigDecimal remaining, BigDecimal sealed, BigDecimal unit) {
        return sealed.signum() == 0 ? BigDecimal.ZERO : remaining.min(sealed).divideToIntegralValue(unit).multiply(unit);
    }
}
