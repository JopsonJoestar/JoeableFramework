package com.joeableframework.ecwms.modules.cost.engine;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.CostModeEnum;
import com.joeableframework.ecwms.common.enums.CostNodeEnum;
import com.joeableframework.ecwms.common.enums.CostRateCodeEnum;
import com.joeableframework.ecwms.common.enums.HandlingModeEnum;
import com.joeableframework.ecwms.common.enums.JobModeEnum;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;

/** 先确定每个项目的合同归属，再在同一合同内按优先级择价。零价也是有效报价。 */
public final class ContractMatch {

    private ContractMatch() {
    }

    public static List<CostTariff> select(CostContext context, CostNodeEnum node, LocalDateTime time,
                                         String shipperId, String skuCostType, Boolean bonded, JobModeEnum jobMode,
                                         HandlingModeEnum handlingMode) {
        var grouped = new EnumMap<CostRateCodeEnum, List<CostTariff>>(CostRateCodeEnum.class);
        for (var tariff : context.candidates()) {
            var contract = tariff.contract();
            var link = tariff.link();
            var rate = tariff.rate();
            if (!tariff.supports(node) || !matches(contract.getShipperId(), shipperId)
                    || !active(time, contract.getEffectiveStartTime(), contract.getEffectiveEndTime())
                    || !active(time, rate.getEffectiveStartTime(), rate.getEffectiveEndTime())
                    || !matches(link.getSkuCostType(), skuCostType) || !matches(rate.getSkuCostType(), skuCostType)
                    || !matches(link.getBonded(), bonded) || !matches(rate.getBonded(), bonded)
                    || !matches(link.getJobMode(), jobMode) || !matches(rate.getJobMode(), jobMode)) {
                continue;
            }
            if (node != CostNodeEnum.STORAGE && (rate.getCostMode() == CostModeEnum.CONTAINER
                    && handlingMode != HandlingModeEnum.CONTAINER || rate.getCostMode() == CostModeEnum.BULK
                    && handlingMode == HandlingModeEnum.CONTAINER)) {
                continue;
            }
            grouped.computeIfAbsent(rate.getCostRateCode(), key -> new ArrayList<>()).add(tariff);
        }
        var result = new ArrayList<CostTariff>();
        String id = context.contract().getCostContractId();
        for (var entry : grouped.entrySet()) {
            var candidates = entry.getValue();
            if (candidates.stream().anyMatch(it -> it.contract().getShipperId() != null)) {
                candidates.removeIf(it -> it.contract().getShipperId() == null);
            }
            if (candidates.stream().noneMatch(it -> it.contract().getCostContractId().equals(id))) {
                continue;
            }
            if (candidates.stream().anyMatch(it -> !it.contract().getCostContractId().equals(id))) {
                throw new BusinessException(ResultCode.RESOURCE_CONFLICT, entry.getKey().getLabel()
                        + "匹配同级合同 " + candidates.stream().map(it -> it.contract().getContractNo()).distinct().toList());
            }
            int priority = candidates.stream().mapToInt(it -> it.link().getRatePriority()).min().orElseThrow();
            var first = candidates.stream().filter(it -> it.link().getRatePriority() == priority).toList();
            if (first.size() > 1) {
                throw new BusinessException(ResultCode.RESOURCE_CONFLICT, entry.getKey().getLabel()
                        + "存在同优先级费率 " + first.stream().map(it -> it.rate().getRateNo()).toList());
            }
            result.add(first.getFirst());
        }
        return result;
    }

    private static boolean matches(Object requirement, Object actual) {
        return requirement == null || requirement.equals(actual);
    }

    private static boolean active(LocalDateTime time, LocalDateTime start, LocalDateTime end) {
        return !time.isBefore(start) && (end == null || time.isBefore(end));
    }
}
