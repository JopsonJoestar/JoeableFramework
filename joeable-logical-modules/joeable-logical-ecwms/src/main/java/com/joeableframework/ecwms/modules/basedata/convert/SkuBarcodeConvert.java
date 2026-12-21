package com.joeableframework.ecwms.modules.basedata.convert;

import com.joeableframework.ecwms.modules.basedata.domain.dto.param.SkuBarcodeParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.SkuBarcodeRow;
import com.joeableframework.ecwms.modules.basedata.domain.entity.SkuBarcode;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper
public interface SkuBarcodeConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "barcode", source = "barcode")
    @Mapping(target = "packLevel", source = "packLevel")
    @Mapping(target = "enabled", source = "enabled")
    @Mapping(target = "remark", source = "remark")
    SkuBarcode toEntity(SkuBarcodeParam param);

    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    @Mapping(target = "barcode", source = "barcode")
    @Mapping(target = "packLevel", source = "packLevel")
    @Mapping(target = "enabled", source = "enabled")
    @Mapping(target = "remark", source = "remark")
    void toEntity(SkuBarcodeParam param, @MappingTarget SkuBarcode entity);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "skuBarcodeId", source = "skuBarcodeId")
    @Mapping(target = "barcode", source = "barcode")
    @Mapping(target = "packLevel", source = "packLevel")
    @Mapping(target = "enabled", source = "enabled")
    @Mapping(target = "remark", source = "remark")
    SkuBarcodeRow toRow(SkuBarcode entity);
}
