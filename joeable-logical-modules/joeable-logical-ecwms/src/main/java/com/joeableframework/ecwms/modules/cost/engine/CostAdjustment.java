package com.joeableframework.ecwms.modules.cost.engine;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.CostGenerationEnum;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostItem;
import lombok.Value;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 以计费事实比较历史有效金额与完整重算结果，包含已消失的业务行。 */
public final class CostAdjustment {

    private CostAdjustment() {
    }

    @Value
    public static class Difference {
        CostItem original;
        CostLine replacement;
        BigDecimal posted;
        BigDecimal delta;
    }

    public static List<Difference> compare(List<CostItem> originals, List<CostItem> adjustments,
                                           List<CostLine> latest) {
        Map<String, CostItem> sources = new LinkedHashMap<>();
        Map<String, BigDecimal> totals = new LinkedHashMap<>();
        for (var item : originals) {
            if (item.getCancelTime() == null && item.getGenerationType() != CostGenerationEnum.MANUAL) {
                sources.put(item.getBillingKey(), item);
                totals.put(item.getBillingKey(), item.getAmount());
            }
        }
        for (var item : adjustments) {
            if (item.getCancelTime() == null && item.getGenerationType() != CostGenerationEnum.MANUAL) {
                sources.putIfAbsent(item.getBillingKey(), item);
                totals.merge(item.getBillingKey(), item.getAmount(), BigDecimal::add);
            }
        }
        Map<String, CostLine> replacements = new LinkedHashMap<>();
        for (var line : latest) {
            String key = line.item().getBillingKey();
            if (replacements.put(key, line) != null) {
                throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "同一次核算出现重复计费项目");
            }
            totals.putIfAbsent(key, BigDecimal.ZERO);
        }
        List<Difference> result = new ArrayList<>();
        totals.forEach((key, posted) -> {
            var next = replacements.get(key);
            var expected = next == null ? BigDecimal.ZERO : next.item().getAmount();
            var delta = expected.subtract(posted);
            if (delta.signum() != 0) {
                result.add(new Difference(sources.get(key), next, posted, delta));
            }
        });
        return result;
    }
}
