package com.joeableframework.ecwms.modules.stock.facade.impl;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.basedata.directory.AuditNameResolver;
import com.joeableframework.ecwms.modules.locner.guard.LocnerCountGuard;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockPageQuery;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockRow;
import com.joeableframework.ecwms.modules.stock.facade.IStockItemFacade;
import com.joeableframework.ecwms.modules.stock.service.IStockItemService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StockItemFacade implements IStockItemFacade {

    private final IStockItemService stockItemService;
    private final AuditNameResolver auditNameResolver;
    private final LocnerCountGuard locnerCountGuard;

    @Override
    public R<PageResult<StockRow>> doPageGrid(StockPageQuery query) {
        locnerCountGuard.checkRead(query.getWarehouseId());
        var page = stockItemService.listSummary(query);
        auditNameResolver.fillAudit(page.getItems());
        return R.ok(page);
    }

    @Override
    public R<PageResult<StockRow>> doDetails(StockPageQuery query) {
        locnerCountGuard.checkRead(query.getWarehouseId());
        var page = stockItemService.listDetails(query);
        auditNameResolver.fillAudit(page.getItems());
        return R.ok(page);
    }

    @Override
    public R<List<StockRow>> doTotals(StockPageQuery query) {
        locnerCountGuard.checkRead(query.getWarehouseId());
        return R.ok(stockItemService.listTotals(query));
    }
}
