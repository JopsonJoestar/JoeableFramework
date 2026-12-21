package com.joeableframework.ecwms.modules.stock.service.impl;

import com.joeableframework.datascope.annotation.DataScope;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockRentMovement;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockEvent;
import com.joeableframework.ecwms.modules.stock.mapper.StockEventMapper;
import com.joeableframework.ecwms.modules.stock.service.IStockEventService;
import com.joeableframework.mybatisplus.service.BaseService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class StockEventService extends BaseService<StockEventMapper, StockEvent> implements IStockEventService {

    @Override
    @DataScope(selfWithinOrg = true)
    public List<StockRentMovement> listRentMovements(String warehouseId, String entrusterId, String shipperId,
                                                     LocalDateTime cutoff, boolean pallets) {
        return getBaseMapper().selectRentMovements(warehouseId, entrusterId, shipperId, cutoff, pallets);
    }
}
