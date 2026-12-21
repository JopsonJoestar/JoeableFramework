package com.joeableframework.ecwms.modules.stock.service;

import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockRestriction;
import java.util.List;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockUsed;
import com.joeableframework.mybatisplus.service.ICrudService;

public interface IStockUsedService extends ICrudService<StockUsed> {

    List<StockRestriction> listRestrictions(String id);
}
