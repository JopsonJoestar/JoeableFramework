package com.joeableframework.ecwms.modules.stock.facade.impl;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.basedata.service.BaseAccess;
import com.joeableframework.ecwms.modules.locner.facade.impl.CountGuard;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockPageQuery;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockRow;
import com.joeableframework.ecwms.modules.stock.facade.IStockEventFacade;
import com.joeableframework.ecwms.modules.stock.service.IStockEventItemService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StockEventFacade implements IStockEventFacade {

    private final IStockEventItemService stockEventItemService;
    private final BaseAccess baseAccess;
    private final CountGuard countGuard;

    @Override
    public R<PageResult<StockRow>> doPageGrid(StockPageQuery query) {
        countGuard.checkRead(query.getWarehouseId());
        var page = stockEventItemService.listEvents(query);
        baseAccess.fillAudit(page.getItems());
        return R.ok(page);
    }
}
