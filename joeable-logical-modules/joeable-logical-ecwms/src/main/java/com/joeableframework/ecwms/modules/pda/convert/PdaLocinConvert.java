package com.joeableframework.ecwms.modules.pda.convert;

import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJob;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaJob;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaWarehouse;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface PdaLocinConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "warehouseId", source = "warehouseId")
    @Mapping(target = "warehouseCode", source = "warehouseCode")
    @Mapping(target = "warehouseName", source = "warehouseName")
    PdaWarehouse toWarehouse(Warehouse warehouse);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "locinJobId", source = "locinJobId")
    @Mapping(target = "locinJobNo", source = "locinJobNo")
    @Mapping(target = "warehouseId", source = "warehouseId")
    @Mapping(target = "locinStatus", source = "locinStatus")
    @Mapping(target = "version", source = "version")
    PdaJob toJob(LocinJob job);
}
