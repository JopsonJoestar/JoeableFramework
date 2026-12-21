package com.joeableframework.ecwms.modules.stock.facade;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockPageQuery;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockRow;

public interface IStockOriginFacade {

    R<PageResult<StockRow>> doPageGrid(StockPageQuery query);
}
