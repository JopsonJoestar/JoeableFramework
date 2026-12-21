package com.joeableframework.ecwms.modules.stock.service.impl;

import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockRestriction;
import java.util.List;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockUsed;
import com.joeableframework.ecwms.modules.stock.mapper.StockUsedMapper;
import com.joeableframework.ecwms.modules.stock.service.IStockUsedService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

@Service
public class StockUsedService extends CrudService<StockUsedMapper, StockUsed> implements IStockUsedService {

    @Override
    public List<StockRestriction> listRestrictions(String id) {
        return getBaseMapper().selectRestrictions(id);
    }
}
