package com.joeableframework.ecwms.modules.pda.facade;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaHit;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaPosition;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaProduct;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockPageQuery;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockRow;

import java.util.List;

public interface IPdaQueryFacade {

    R<List<PdaHit>> doScan(String warehouseId, String keyword);

    R<PageResult<StockRow>> doStock(StockPageQuery query);

    R<PageResult<PdaProduct>> doSku(StockPageQuery query);

    R<PageResult<PdaPosition>> doBin(StockPageQuery query);

    R<PageResult<StockRow>> doPallet(StockPageQuery query);

    R<PageResult<StockRow>> doWorkStock(StockPageQuery query);

    R<PageResult<PdaPosition>> doWorkBin(StockPageQuery query);
}
