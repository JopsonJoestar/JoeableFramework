package com.joeableframework.ecwms.modules.stock.facade;

import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockPageQuery;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockRestriction;

import java.util.List;

public interface IStockUsedFacade {

    R<List<StockRestriction>> doPageGrid(StockPageQuery query);
}
