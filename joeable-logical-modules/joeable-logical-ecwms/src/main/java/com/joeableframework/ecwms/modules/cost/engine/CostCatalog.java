package com.joeableframework.ecwms.modules.cost.engine;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Currency;
import com.joeableframework.ecwms.modules.basedata.service.ICurrencyService;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostContract;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostContractRate;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostRate;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostRateRange;
import com.joeableframework.ecwms.modules.cost.service.ICostContractRateService;
import com.joeableframework.ecwms.modules.cost.service.ICostContractService;
import com.joeableframework.ecwms.modules.cost.service.ICostRateRangeService;
import com.joeableframework.ecwms.modules.cost.service.ICostRateService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class CostCatalog {

    private final DataAccessScope access;
    private final ICostContractService contractService;
    private final ICostContractRateService linkService;
    private final ICostRateService rateService;
    private final ICostRateRangeService rangeService;
    private final ICurrencyService currencyService;

    public CostContext require(String costContractId) {
        var contract = contractService.getOptById(costContractId).orElseThrow(
                () -> new BusinessException(ResultCode.INVALID_ARGUMENT, "合同不存在"));
        access.requireVisible(contract.getSysOrgCode(), contract.getCreateId());
        var warehouse = access.requireWarehouse(contract.getWarehouseId());
        if (!warehouse.getSysOrgCode().equals(contract.getSysOrgCode()) || contract.getAuditTime() == null
                || !Boolean.TRUE.equals(contract.getEnabled())) {
            throw new BusinessException(ResultCode.BUSINESS_RULE_VIOLATION, "请核对合同归属、审核及启用状态");
        }
        access.requireService(contract.getWarehouseId(), contract.getEntrusterId());
        var currency = currencyService.getOneOpt(Wrappers.<Currency>lambdaQuery()
                .eq(Currency::getCurrencyCode, contract.getCurrencyCode()).eq(Currency::getEnabled, true))
                .orElseThrow(() -> new BusinessException(ResultCode.INVALID_ARGUMENT, "合同币别不可用"));
        var all = candidates(contract);
        var tariffs = all.stream().filter(it -> costContractId.equals(it.link().getCostContractId())).toList();
        return new CostContext(contract, warehouse, currency, tariffs, all);
    }

    /** 即使只试算一个合同，也要检查相同结算关系下的货主专属条款。 */
    private List<CostTariff> candidates(CostContract target) {
        var contracts = contractService.list(Wrappers.<CostContract>lambdaQuery()
                .eq(CostContract::getWarehouseId, target.getWarehouseId())
                .eq(CostContract::getSysOrgCode, target.getSysOrgCode())
                .eq(CostContract::getEntrusterId, target.getEntrusterId())
                .eq(CostContract::getCostCustomerId, target.getCostCustomerId())
                .eq(CostContract::getIeTag, target.getIeTag())
                .eq(target.getServiceRole() != null, CostContract::getServiceRole, target.getServiceRole())
                .eq(CostContract::getEnabled, true).isNotNull(CostContract::getAuditTime)
                .lt(target.getEffectiveEndTime() != null, CostContract::getEffectiveStartTime, target.getEffectiveEndTime())
                .and(q -> q.isNull(CostContract::getEffectiveEndTime)
                        .or().gt(CostContract::getEffectiveEndTime, target.getEffectiveStartTime())))
                .stream().collect(Collectors.toMap(CostContract::getCostContractId, Function.identity()));
        if (!contracts.containsKey(target.getCostContractId())) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "合同已发生变化，请重新选择");
        }
        var links = linkService.list(Wrappers.<CostContractRate>lambdaQuery()
                .in(CostContractRate::getCostContractId, contracts.keySet())
                .eq(CostContractRate::getEnabled, true).orderByAsc(CostContractRate::getCostContractRateId));
        if (links.isEmpty()) {
            return List.of();
        }
        var ids = links.stream().map(CostContractRate::getCostRateId).distinct().toList();
        var rates = rateService.listByIds(ids).stream().collect(Collectors.toMap(CostRate::getCostRateId, Function.identity()));
        var ranges = rangeService.list(Wrappers.<CostRateRange>lambdaQuery()
                .in(CostRateRange::getCostRateId, ids).orderByAsc(CostRateRange::getRangeOrder))
                .stream().collect(Collectors.groupingBy(CostRateRange::getCostRateId));
        var result = new ArrayList<CostTariff>();
        for (var link : links) {
            var contract = contracts.get(link.getCostContractId());
            var rate = rates.get(link.getCostRateId());
            if (rate == null || !contract.getWarehouseId().equals(rate.getWarehouseId())
                    || !contract.getSysOrgCode().equals(rate.getSysOrgCode())
                    || !Objects.equals(contract.getCurrencyCode(), rate.getCurrencyCode())
                    || contract.getIeTag() != rate.getIeTag()) {
                throw new BusinessException(ResultCode.BUSINESS_RULE_VIOLATION, "合同费率不存在或结算条件不一致");
            }
            if (rate.getAuditTime() != null && Boolean.TRUE.equals(rate.getEnabled())) {
                result.add(new CostTariff(contract, link, rate, ranges.getOrDefault(rate.getCostRateId(), List.of())));
            }
        }
        return List.copyOf(result);
    }
}
