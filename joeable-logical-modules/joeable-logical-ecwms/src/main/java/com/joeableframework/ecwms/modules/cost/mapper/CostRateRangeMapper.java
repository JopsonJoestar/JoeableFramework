package com.joeableframework.ecwms.modules.cost.mapper;

import com.joeableframework.ecwms.modules.cost.domain.entity.CostRateRange;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CostRateRangeMapper extends CrudMapper<CostRateRange> {
}
