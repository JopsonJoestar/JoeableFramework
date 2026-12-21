package com.joeableframework.ecwms.modules.stock.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.datascope.annotation.DataScope;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockPageQuery;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockRow;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockOrigin;
import com.joeableframework.ecwms.modules.stock.mapper.StockOriginMapper;
import com.joeableframework.ecwms.modules.stock.service.IStockOriginService;
import com.joeableframework.mybatisplus.service.BaseService;
import org.springframework.stereotype.Service;

@Service
public class StockOriginService extends BaseService<StockOriginMapper, StockOrigin> implements IStockOriginService {

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<StockRow> listOrigins(StockPageQuery query) {
        var page = getBaseMapper().selectOrigins(Page.of(query.getPage(), query.getPageSize()), query);
        return new PageResult<>(page.getRecords(), page.getTotal());
    }
}
