package com.joeableframework.ecwms.modules.cost.engine;

import com.joeableframework.ecwms.common.enums.CostNodeEnum;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostContract;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostContractRate;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostRate;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostRateRange;

import java.util.List;

public record CostTariff(CostContract contract, CostContractRate link, CostRate rate, List<CostRateRange> ranges) {

    public boolean supports(CostNodeEnum node) {
        // 节点由审核过的枚举数组生成，匹配完整的 JSON 字符串元素。
        return rate.getBusinessNodes() != null && rate.getBusinessNodes().contains("\"" + node.getCode() + "\"");
    }
}
