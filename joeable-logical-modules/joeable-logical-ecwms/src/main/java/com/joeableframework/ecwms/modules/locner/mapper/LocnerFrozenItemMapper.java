package com.joeableframework.ecwms.modules.locner.mapper;

import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerFrozenItem;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface LocnerFrozenItemMapper extends CrudMapper<LocnerFrozenItem> {
}
