package com.joeableframework.ecwms.modules.locout.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutJobPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJob;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface LocoutJobMapper extends CrudMapper<LocoutJob> {

    Page<LocoutJob> selectPageGrid(Page<LocoutJob> page, @Param("query") LocoutJobPageQuery query);

    String selectLastNumber(@Param("prefix") String prefix);
}
