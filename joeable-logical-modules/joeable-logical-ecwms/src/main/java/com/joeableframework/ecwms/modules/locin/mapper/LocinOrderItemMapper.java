package com.joeableframework.ecwms.modules.locin.mapper;

import com.joeableframework.ecwms.modules.locin.domain.entity.LocinOrderItem;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface LocinOrderItemMapper extends CrudMapper<LocinOrderItem> {
}
