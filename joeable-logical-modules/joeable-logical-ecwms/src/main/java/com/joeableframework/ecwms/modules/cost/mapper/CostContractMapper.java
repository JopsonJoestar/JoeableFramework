package com.joeableframework.ecwms.modules.cost.mapper;

import com.joeableframework.ecwms.modules.cost.domain.entity.CostContract;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface CostContractMapper extends CrudMapper<CostContract> {

    Integer getLastRevision(@Param("contractNo") String contractNo);
}
