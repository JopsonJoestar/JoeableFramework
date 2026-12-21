package com.joeableframework.ecwms.modules.stock.service;

import com.joeableframework.ecwms.common.persistence.AppendOnlyOperations;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockRentMovement;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockEvent;

import java.time.LocalDateTime;
import java.util.List;

public interface IStockEventService extends AppendOnlyOperations<StockEvent> {

    List<StockRentMovement> listRentMovements(String warehouseId, String entrusterId, String shipperId,
                                              LocalDateTime cutoff, boolean pallets);
}
