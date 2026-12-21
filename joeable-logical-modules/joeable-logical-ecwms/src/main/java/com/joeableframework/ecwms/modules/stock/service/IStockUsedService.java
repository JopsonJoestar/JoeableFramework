package com.joeableframework.ecwms.modules.stock.service;

import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockRestriction;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockUsed;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.List;
import java.util.Optional;

public interface IStockUsedService extends ICrudService<StockUsed> {

    List<StockRestriction> listRestrictions(String id);

    Optional<StockUsed> getByTaskAndStockForUpdate(String taskId, String stockItemId);

    Optional<StockUsed> getByMoveAndStockForUpdate(String moveItemId, String stockItemId);
}
