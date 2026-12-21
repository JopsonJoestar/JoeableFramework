package com.joeableframework.ecwms.modules.stock.facade.impl;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.basedata.service.BaseAccess;
import com.joeableframework.ecwms.modules.locner.facade.impl.CountGuard;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockPageQuery;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockRow;
import com.joeableframework.ecwms.modules.stock.facade.IStockOriginFacade;
import com.joeableframework.ecwms.modules.stock.service.IStockOriginService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StockOriginFacade implements IStockOriginFacade {

    private final IStockOriginService stockOriginService;
    private final BaseAccess baseAccess;
    private final CountGuard countGuard;

    @Override
    public R<PageResult<StockRow>> doPageGrid(StockPageQuery query) {
        countGuard.checkRead(query.getWarehouseId());
        var page = stockOriginService.listOrigins(query);
        baseAccess.fillAudit(page.getItems());
        return R.ok(page);
    }
}
