package com.joeableframework.admin.modules.basedata.mapper;

import com.joeableframework.admin.modules.basedata.domain.entity.SysDict;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SysDictMapper extends CrudMapper<SysDict> {
}
