package com.joeableframework.ecwms.modules.locout.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutOrderPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutOrder;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface LocoutOrderMapper extends CrudMapper<LocoutOrder> {

    Page<LocoutOrder> selectPageGrid(Page<LocoutOrder> page, @Param("query") LocoutOrderPageQuery query);

    String selectLastNumber(@Param("prefix") String prefix);
}
