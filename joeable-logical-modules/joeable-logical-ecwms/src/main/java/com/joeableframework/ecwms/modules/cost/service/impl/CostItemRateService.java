package com.joeableframework.ecwms.modules.cost.service.impl;

import com.joeableframework.ecwms.modules.cost.domain.entity.CostItemRate;
import com.joeableframework.ecwms.modules.cost.mapper.CostItemRateMapper;
import com.joeableframework.ecwms.modules.cost.service.ICostItemRateService;
import com.joeableframework.ecwms.modules.stock.service.impl.StockAppendService;
import org.springframework.stereotype.Service;

@Service
public class CostItemRateService extends StockAppendService<CostItemRateMapper, CostItemRate>
        implements ICostItemRateService {
}
