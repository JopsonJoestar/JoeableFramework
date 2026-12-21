package com.joeableframework.ecwms.modules.cost.mapper;

import com.joeableframework.ecwms.modules.cost.domain.entity.CostRate;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface CostRateMapper extends CrudMapper<CostRate> {

    boolean existsByRateNo(@Param("rateNo") String rateNo);
}
