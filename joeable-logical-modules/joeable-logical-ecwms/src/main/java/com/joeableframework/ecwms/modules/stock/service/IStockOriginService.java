package com.joeableframework.ecwms.modules.stock.service;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.common.persistence.AppendOnlyOperations;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockPageQuery;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockRow;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockOrigin;

public interface IStockOriginService extends AppendOnlyOperations<StockOrigin> {

    PageResult<StockRow> listOrigins(StockPageQuery query);
}
