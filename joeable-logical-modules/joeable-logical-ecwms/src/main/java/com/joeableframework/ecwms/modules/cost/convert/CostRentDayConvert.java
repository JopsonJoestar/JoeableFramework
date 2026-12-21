package com.joeableframework.ecwms.modules.cost.convert;

import com.joeableframework.ecwms.modules.cost.domain.dto.result.RentBasis;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.RentRow;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostRentDay;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface CostRentDayConvert {

    @Mapping(target = "basis", source = "basis")
    @Mapping(target = "changed", ignore = true)
    @Mapping(target = "previousValue", ignore = true)
    @Mapping(target = "previousAmount", ignore = true)
    RentRow toRow(CostRentDay row, RentBasis basis);
}
