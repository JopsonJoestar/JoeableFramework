package com.joeableframework.ecwms.modules.basedata.mapper;

import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaProduct;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockPageQuery;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Sku;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface SkuMapper extends CrudMapper<Sku> {

    boolean existsLocinOrStockReference(@Param("skuId") String skuId);

    Page<BaseOption> selectOptions(Page<BaseOption> page, @Param("query") BaseOptionQuery query);

    Page<PdaProduct> selectProducts(Page<PdaProduct> page, @Param("q") StockPageQuery query);
}
