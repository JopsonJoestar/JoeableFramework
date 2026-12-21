package com.joeableframework.ecwms.modules.cost.convert;

import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostRateRangeParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.CostRateRangeRow;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostRateRange;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface CostRateRangeConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "rangeStart", source = "rangeStart")
    @Mapping(target = "rangeEnd", source = "rangeEnd")
    @Mapping(target = "price", source = "price")
    @Mapping(target = "remark", source = "remark")
    CostRateRange toEntity(CostRateRangeParam param);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "rangeStart", source = "rangeStart")
    @Mapping(target = "rangeEnd", source = "rangeEnd")
    @Mapping(target = "price", source = "price")
    @Mapping(target = "remark", source = "remark")
    CostRateRangeRow toRow(CostRateRange entity);
}
