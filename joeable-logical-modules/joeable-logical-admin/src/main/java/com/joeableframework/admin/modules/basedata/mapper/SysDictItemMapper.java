package com.joeableframework.admin.modules.basedata.mapper;

import com.joeableframework.admin.modules.basedata.domain.entity.SysDictItem;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SysDictItemMapper extends CrudMapper<SysDictItem> {
}
