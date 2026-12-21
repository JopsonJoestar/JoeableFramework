package com.joeableframework.ecwms.modules.cost.service.impl;

import com.joeableframework.ecwms.modules.cost.domain.entity.CostRateRange;
import com.joeableframework.ecwms.modules.cost.mapper.CostRateRangeMapper;
import com.joeableframework.ecwms.modules.cost.service.ICostRateRangeService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

@Service
public class CostRateRangeService extends CrudService<CostRateRangeMapper, CostRateRange>
        implements ICostRateRangeService {
}
