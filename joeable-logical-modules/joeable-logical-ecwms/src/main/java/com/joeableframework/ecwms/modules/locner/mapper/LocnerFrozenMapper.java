package com.joeableframework.ecwms.modules.locner.mapper;

import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerFrozen;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface LocnerFrozenMapper extends CrudMapper<LocnerFrozen> {

    String selectLastNumber(@Param("prefix") String prefix);
}
