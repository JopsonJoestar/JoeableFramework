package com.joeableframework.ecwms.modules.locin.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinJobPageQuery;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinWorkPageQuery;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJob;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface LocinJobMapper extends CrudMapper<LocinJob> {

    Page<LocinJob> selectPageGrid(Page<LocinJob> page, @Param("query") LocinJobPageQuery query);

    Page<LocinJob> selectPending(Page<LocinJob> page, @Param("query") LocinWorkPageQuery query);

    String selectLastNumber(@Param("prefix") String prefix);
}
