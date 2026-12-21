package com.joeableframework.ecwms.modules.basedata.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WarehouseEntruster;
import com.joeableframework.ecwms.modules.basedata.mapper.WarehouseEntrusterMapper;
import com.joeableframework.ecwms.modules.basedata.service.IWarehouseEntrusterService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class WarehouseEntrusterService extends CrudService<WarehouseEntrusterMapper, WarehouseEntruster> implements IWarehouseEntrusterService {

    @Override
    public List<WarehouseEntruster> listByWarehouseId(String warehouseId) {
        return list(Wrappers.<WarehouseEntruster>lambdaQuery()
                .eq(WarehouseEntruster::getWarehouseId, warehouseId)
                .orderByAsc(WarehouseEntruster::getCreateTime, WarehouseEntruster::getWarehouseEntrusterId));
    }

    @Override
    public boolean existsByWarehouseId(String warehouseId) {
        return exists(Wrappers.<WarehouseEntruster>lambdaQuery().eq(WarehouseEntruster::getWarehouseId, warehouseId));
    }

    @Override
    public boolean existsByEntrusterId(String entrusterId) {
        return exists(Wrappers.<WarehouseEntruster>lambdaQuery().eq(WarehouseEntruster::getEntrusterId, entrusterId));
    }
}
