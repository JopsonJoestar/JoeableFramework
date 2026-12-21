package com.joeableframework.ecwms.modules.basedata.convert;

import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareBinBatchUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareBinCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareBinUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.WareBinRow;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareBin;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper
public interface WareBinConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "warehouseId", source = "warehouseId")
    @Mapping(target = "wareBinCode", source = "wareBinCode")
    @Mapping(target = "wareBinName", source = "wareBinName")
    @Mapping(target = "wareZoneId", source = "wareZoneId")
    @Mapping(target = "wareBinBarcode", source = "wareBinBarcode")
    @Mapping(target = "wareBinType", source = "wareBinType")
    @Mapping(target = "wareBinLength", source = "wareBinLength")
    @Mapping(target = "wareBinWidth", source = "wareBinWidth")
    @Mapping(target = "wareBinHeight", source = "wareBinHeight")
    @Mapping(target = "maxQty", source = "maxQty")
    @Mapping(target = "maxVolume", source = "maxVolume")
    @Mapping(target = "maxArea", source = "maxArea")
    @Mapping(target = "maxWeight", source = "maxWeight")
    @Mapping(target = "maxPalletQty", source = "maxPalletQty")
    @Mapping(target = "qtyUnit", source = "qtyUnit")
    @Mapping(target = "volumeUnit", source = "volumeUnit")
    @Mapping(target = "areaUnit", source = "areaUnit")
    @Mapping(target = "weightUnit", source = "weightUnit")
    @Mapping(target = "sizeUnit", source = "sizeUnit")
    @Mapping(target = "wareBinRow", source = "wareBinRow")
    @Mapping(target = "wareBinColumn", source = "wareBinColumn")
    @Mapping(target = "wareBinLayer", source = "wareBinLayer")
    @Mapping(target = "putOrder", source = "putOrder")
    @Mapping(target = "pickOrder", source = "pickOrder")
    @Mapping(target = "remark", source = "remark")
    @Mapping(target = "enabled", source = "enabled", defaultValue = "true")
    WareBin toEntity(WareBinCreateParam param);

    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    @Mapping(target = "wareBinName", source = "wareBinName")
    @Mapping(target = "wareZoneId", source = "wareZoneId")
    @Mapping(target = "wareBinBarcode", source = "wareBinBarcode")
    @Mapping(target = "wareBinType", source = "wareBinType")
    @Mapping(target = "wareBinLength", source = "wareBinLength")
    @Mapping(target = "wareBinWidth", source = "wareBinWidth")
    @Mapping(target = "wareBinHeight", source = "wareBinHeight")
    @Mapping(target = "maxQty", source = "maxQty")
    @Mapping(target = "maxVolume", source = "maxVolume")
    @Mapping(target = "maxArea", source = "maxArea")
    @Mapping(target = "maxWeight", source = "maxWeight")
    @Mapping(target = "maxPalletQty", source = "maxPalletQty")
    @Mapping(target = "qtyUnit", source = "qtyUnit")
    @Mapping(target = "volumeUnit", source = "volumeUnit")
    @Mapping(target = "areaUnit", source = "areaUnit")
    @Mapping(target = "weightUnit", source = "weightUnit")
    @Mapping(target = "sizeUnit", source = "sizeUnit")
    @Mapping(target = "wareBinRow", source = "wareBinRow")
    @Mapping(target = "wareBinColumn", source = "wareBinColumn")
    @Mapping(target = "wareBinLayer", source = "wareBinLayer")
    @Mapping(target = "putOrder", source = "putOrder")
    @Mapping(target = "pickOrder", source = "pickOrder")
    @Mapping(target = "remark", source = "remark")
    void toEntity(WareBinUpdateParam param, @MappingTarget WareBin wareBin);

    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "wareBinType", source = "wareBinType")
    @Mapping(target = "wareBinLength", source = "wareBinLength")
    @Mapping(target = "wareBinWidth", source = "wareBinWidth")
    @Mapping(target = "wareBinHeight", source = "wareBinHeight")
    @Mapping(target = "maxQty", source = "maxQty")
    @Mapping(target = "maxVolume", source = "maxVolume")
    @Mapping(target = "maxArea", source = "maxArea")
    @Mapping(target = "maxWeight", source = "maxWeight")
    @Mapping(target = "maxPalletQty", source = "maxPalletQty")
    @Mapping(target = "qtyUnit", source = "qtyUnit")
    @Mapping(target = "volumeUnit", source = "volumeUnit")
    @Mapping(target = "areaUnit", source = "areaUnit")
    @Mapping(target = "weightUnit", source = "weightUnit")
    @Mapping(target = "sizeUnit", source = "sizeUnit")
    @Mapping(target = "enabled", source = "enabled")
    void applyChanges(WareBinBatchUpdateParam param, @MappingTarget WareBin wareBin);

    WareBinRow toRow(WareBin wareBin);
}
