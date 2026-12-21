package com.joeableframework.ecwms.modules.locout.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutJobTaskPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobTaskItem;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface LocoutJobTaskItemMapper extends CrudMapper<LocoutJobTaskItem> {

    Page<LocoutJobTaskItem> selectPageGrid(Page<LocoutJobTaskItem> page, @Param("query") LocoutJobTaskPageQuery query);
}
