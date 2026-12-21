package com.joeableframework.ecwms.modules.rule.engine;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.RuleRow;

import java.util.List;
import java.util.Optional;

/** 主规则仅按优先级选择一次。空范围是通配，冲突判断不依赖调用人能看到的行。 */
public final class RuleMatch {

    private RuleMatch() {
    }

    public static boolean overlaps(RuleRow a, RuleRow b) {
        return a.getWarehouseId().equals(b.getWarehouseId()) && a.getRulePriority().equals(b.getRulePriority())
                && intersects(a.getEntrusterId(), b.getEntrusterId())
                && intersects(a.getSkuId(), b.getSkuId()) && intersects(a.getCarrierId(), b.getCarrierId());
    }

    private static boolean intersects(String left, String right) {
        return left == null || right == null || left.equals(right);
    }

    public static Optional<RuleRow> select(List<RuleRow> rules, String warehouseId, String entrusterId,
                                           String skuId, String carrierId) {
        RuleRow best = null;
        for (RuleRow rule : rules) {
            if (!warehouseId.equals(rule.getWarehouseId())
                    || rule.getEntrusterId() != null && !rule.getEntrusterId().equals(entrusterId)
                    || rule.getSkuId() != null && !rule.getSkuId().equals(skuId)
                    || rule.getCarrierId() != null && !rule.getCarrierId().equals(carrierId)) {
                continue;
            }
            if (best == null || rule.getRulePriority() < best.getRulePriority()) {
                best = rule;
            } else if (rule.getRulePriority().equals(best.getRulePriority())) {
                throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "匹配到同优先级冲突规则");
            }
        }
        return Optional.ofNullable(best);
    }
}
