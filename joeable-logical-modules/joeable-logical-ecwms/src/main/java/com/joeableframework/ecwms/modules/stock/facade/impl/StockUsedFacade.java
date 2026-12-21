package com.joeableframework.ecwms.modules.stock.facade.impl;

import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.locner.guard.LocnerCountGuard;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockPageQuery;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockRestriction;
import com.joeableframework.ecwms.modules.stock.facade.IStockUsedFacade;
import com.joeableframework.ecwms.modules.stock.service.IStockItemService;
import com.joeableframework.ecwms.modules.stock.service.IStockUsedService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StockUsedFacade implements IStockUsedFacade {

    private final LocnerCountGuard locnerCountGuard;
    private final IStockItemService stockItemService;
    private final IStockUsedService stockUsedService;

    @Override
    public R<List<StockRestriction>> doPageGrid(StockPageQuery query) {
        locnerCountGuard.checkRead(query.getWarehouseId());
        if (query.getStockItemId() == null || stockItemService.listDetails(query).getItems().isEmpty()) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE, "库存不存在或超出权限范围");
        }
        return R.ok(stockUsedService.listRestrictions(query.getStockItemId()));
    }
}
