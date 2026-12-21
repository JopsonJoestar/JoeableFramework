package com.joeableframework.ecwms.modules.cost.engine;

import com.joeableframework.ecwms.modules.cost.domain.entity.CostItem;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostItemRate;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostRentDay;

import java.util.List;

public record CostLine(CostItem item, CostItemRate snapshot, List<CostRentDay> days) {
}
