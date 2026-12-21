package com.joeableframework.ecwms.modules.basedata.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface WarehouseMapper extends CrudMapper<Warehouse> {

    boolean existsLocinOrStockReference(@Param("warehouseId") String warehouseId);

    Page<BaseOption> selectOptions(Page<BaseOption> page, @Param("query") BaseOptionQuery query);
}
