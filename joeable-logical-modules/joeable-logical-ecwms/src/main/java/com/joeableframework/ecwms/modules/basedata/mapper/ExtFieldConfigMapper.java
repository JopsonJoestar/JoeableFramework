package com.joeableframework.ecwms.modules.basedata.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.ExtFieldConfigPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.entity.ExtFieldConfig;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ExtFieldConfigMapper extends CrudMapper<ExtFieldConfig> {

    Page<ExtFieldConfig> selectConfigPage(Page<ExtFieldConfig> page, @Param("query") ExtFieldConfigPageQuery query);
}
