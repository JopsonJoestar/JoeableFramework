package com.joeableframework.ecwms.modules.basedata.service;

import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaProduct;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockPageQuery;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.SkuPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Sku;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.List;
import java.util.Map;

public interface ISkuService extends ICrudService<Sku> {

    boolean existsLocinOrStockReference(String skuId);

    boolean existsByEntrusterId(String entrusterId);

    PageResult<Sku> listPage(SkuPageQuery query, List<String> skuIds, Map<String, Object> attributes);

    boolean existsByPackId(String packId);

    boolean updateEnabledById(Sku entity, Boolean enabled);

    boolean deleteByIdAndVersion(Sku entity);

    PageResult<BaseOption> listOptions(BaseOptionQuery query);

    PageResult<BaseOption> listServedOptions(BaseOptionQuery query);

    PageResult<PdaProduct> listProducts(StockPageQuery query);
}
