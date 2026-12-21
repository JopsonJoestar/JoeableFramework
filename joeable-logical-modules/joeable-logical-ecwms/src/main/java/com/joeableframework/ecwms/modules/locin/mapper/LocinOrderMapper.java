package com.joeableframework.ecwms.modules.locin.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinOrderPageQuery;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinOrder;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface LocinOrderMapper extends CrudMapper<LocinOrder> {

    Page<LocinOrder> selectPageGrid(Page<LocinOrder> page, @Param("query") LocinOrderPageQuery query);

    String selectLastNumber(@Param("prefix") String prefix);
}
