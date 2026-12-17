package com.joeableframework.admin.modules.logging.mapper;

import com.joeableframework.admin.modules.logging.domain.entity.SysLoginLog;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SysLoginLogMapper extends CrudMapper<SysLoginLog> {
}
