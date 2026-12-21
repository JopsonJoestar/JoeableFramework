package com.joeableframework.ecwms.modules.stock.facade;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockPageQuery;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockRow;

import java.util.List;

public interface IStockItemFacade {

    R<PageResult<StockRow>> doPageGrid(StockPageQuery query);

    R<PageResult<StockRow>> doDetails(StockPageQuery query);

    R<List<StockRow>> doTotals(StockPageQuery query);
}
