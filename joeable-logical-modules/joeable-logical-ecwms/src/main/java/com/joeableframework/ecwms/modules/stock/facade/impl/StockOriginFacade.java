package com.joeableframework.ecwms.modules.stock.facade.impl;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.basedata.directory.AuditNameResolver;
import com.joeableframework.ecwms.modules.locner.guard.LocnerCountGuard;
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
    private final AuditNameResolver auditNameResolver;
    private final LocnerCountGuard locnerCountGuard;

    @Override
    public R<PageResult<StockRow>> doPageGrid(StockPageQuery query) {
        locnerCountGuard.checkRead(query.getWarehouseId());
        var page = stockOriginService.listOrigins(query);
        auditNameResolver.fillAudit(page.getItems());
        return R.ok(page);
    }
}
