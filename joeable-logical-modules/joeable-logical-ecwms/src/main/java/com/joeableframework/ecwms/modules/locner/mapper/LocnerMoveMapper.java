package com.joeableframework.ecwms.modules.locner.mapper;

import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerMove;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface LocnerMoveMapper extends CrudMapper<LocnerMove> {

    String selectLastNumber(@Param("prefix") String prefix);
}
