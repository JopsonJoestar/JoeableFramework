package com.joeableframework.ecwms.modules.cost.service.impl;

import com.joeableframework.ecwms.modules.cost.domain.entity.CostItemRate;
import com.joeableframework.ecwms.modules.cost.mapper.CostItemRateMapper;
import com.joeableframework.ecwms.modules.cost.service.ICostItemRateService;
import com.joeableframework.mybatisplus.service.BaseService;
import org.springframework.stereotype.Service;

@Service
public class CostItemRateService extends BaseService<CostItemRateMapper, CostItemRate>
        implements ICostItemRateService {
}
