package com.joeableframework.ecwms.modules.cost.service.impl;

import com.joeableframework.ecwms.modules.cost.domain.entity.CostContractRate;
import com.joeableframework.ecwms.modules.cost.mapper.CostContractRateMapper;
import com.joeableframework.ecwms.modules.cost.service.ICostContractRateService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

@Service
public class CostContractRateService extends CrudService<CostContractRateMapper, CostContractRate>
        implements ICostContractRateService {
}
