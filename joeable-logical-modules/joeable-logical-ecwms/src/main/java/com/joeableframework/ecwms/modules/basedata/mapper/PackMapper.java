package com.joeableframework.ecwms.modules.basedata.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Pack;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface PackMapper extends CrudMapper<Pack> {

    boolean existsLocinOrStockReference(@Param("packId") String packId);

    Page<BaseOption> selectOptions(Page<BaseOption> page, @Param("query") BaseOptionQuery query);
}
