package com.joeableframework.ecwms.modules.basedata.service;

import com.joeableframework.ecwms.modules.basedata.domain.entity.WarehouseEntruster;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.List;

public interface IWarehouseEntrusterService extends ICrudService<WarehouseEntruster> {

    List<WarehouseEntruster> listByWarehouseId(String warehouseId);

    boolean existsByWarehouseId(String warehouseId);

    boolean existsByEntrusterId(String entrusterId);
}
