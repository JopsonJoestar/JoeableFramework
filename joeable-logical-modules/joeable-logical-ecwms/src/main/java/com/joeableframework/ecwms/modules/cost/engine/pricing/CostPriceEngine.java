package com.joeableframework.ecwms.modules.cost.engine.pricing;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.CostFormulaEnum;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostRate;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostRateRange;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/** 计价只在整笔费用计算完毕后按币别精度舍入。 */
public final class CostPriceEngine {

    private CostPriceEngine() {
    }

    @Schema(description = "命中费率区间的计价过程")
    public record Step(
            @Schema(description = "下限，含起点") BigDecimal start,
            @Schema(description = "上限，不含终点，空值表示无上限") BigDecimal end,
            @Schema(description = "本段应计量") BigDecimal value,
            @Schema(description = "本段单价") BigDecimal price,
            @Schema(description = "本段金额，尚未按币别舍入") BigDecimal amount) {
    }

    @Schema(description = "费率计价结果")
    public record Price(
            @Schema(description = "币别精度下的最终金额") BigDecimal amount,
            @Schema(description = "保底前的计价金额") BigDecimal rawAmount,
            @Schema(description = "为达到最低收费而补足的金额") BigDecimal minimumAdded,
            @Schema(description = "各段计算明细") List<Step> steps) {
    }

    public static void validate(CostRate rate, List<CostRateRange> ranges) {
        var formula = rate.getFormulaCode();
        if (formula == null || rate.getMinimumAmount() != null && rate.getMinimumAmount().signum() < 0) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请选择计价方式，最低收费不能为负");
        }
        if (formula == CostFormulaEnum.STANDARD || formula == CostFormulaEnum.FIXED) {
            if (rate.getPrice() == null || rate.getPrice().signum() < 0 || ranges != null && !ranges.isEmpty()) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "普通计价或固定金额需要非负单价且不能设置阶梯");
            }
            return;
        }
        if (ranges == null || ranges.isEmpty()) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "阶梯价格不能为空");
        }
        BigDecimal lower = BigDecimal.ZERO;
        for (var range : ranges) {
            if (lower == null || range.getRangeStart() == null || lower.compareTo(range.getRangeStart()) != 0
                    || range.getRangeEnd() != null && range.getRangeEnd().compareTo(lower) <= 0
                    || range.getPrice() == null || range.getPrice().signum() < 0) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "阶梯须从零连续递增，仅末档可无上限，单价不能为负");
            }
            lower = range.getRangeEnd();
        }
    }

    public static Price price(CostRate rate, List<CostRateRange> ranges, BigDecimal value, int decimalPlaces) {
        validate(rate, ranges);
        if (value == null || value.signum() < 0 || decimalPlaces < 0 || decimalPlaces > 6) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "计费数量或币别精度无效");
        }
        var steps = new ArrayList<Step>();
        if (value.signum() > 0) {
            switch (rate.getFormulaCode()) {
                case STANDARD -> steps.add(new Step(BigDecimal.ZERO, null, value, rate.getPrice(), value.multiply(rate.getPrice())));
                case FIXED -> steps.add(new Step(BigDecimal.ZERO, null, BigDecimal.ONE, rate.getPrice(), rate.getPrice()));
                case TIER, PROGRESSIVE -> tier(rate.getFormulaCode(), ranges, value, steps);
            }
        }
        var raw = steps.stream().map(Step::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        var amount = value.signum() == 0 || rate.getMinimumAmount() == null ? raw : raw.max(rate.getMinimumAmount());
        return new Price(amount.setScale(decimalPlaces, RoundingMode.HALF_UP), raw, amount.subtract(raw), List.copyOf(steps));
    }

    private static void tier(CostFormulaEnum formula, List<CostRateRange> ranges, BigDecimal value, List<Step> steps) {
        for (var range : ranges) {
            var end = range.getRangeEnd();
            boolean hit = end == null || value.compareTo(end) < 0;
            if (formula == CostFormulaEnum.PROGRESSIVE || hit) {
                var part = formula == CostFormulaEnum.TIER ? value
                        : (hit ? value : end).subtract(range.getRangeStart());
                if (part.signum() > 0) {
                    steps.add(new Step(range.getRangeStart(), end, part, range.getPrice(), part.multiply(range.getPrice())));
                }
            }
            if (hit) {
                return;
            }
        }
        throw new BusinessException(ResultCode.BUSINESS_RULE_VIOLATION, "应计数量超出费率阶梯范围");
    }
}
