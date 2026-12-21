package com.joeableframework.ecwms.modules.cost.engine;

import com.joeableframework.ecwms.modules.basedata.domain.entity.Currency;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostContract;

import java.util.List;

/** 当前合同的费率与可能影响同一收费项目归属的全部有效候选。 */
public record CostContext(CostContract contract, Warehouse warehouse, Currency currency,
                          List<CostTariff> tariffs, List<CostTariff> candidates) {
}
