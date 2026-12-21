package com.joeableframework.ecwms.modules.basedata.convert;

import com.joeableframework.ecwms.modules.basedata.domain.dto.param.SkuPackParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.SkuPackRow;
import com.joeableframework.ecwms.modules.basedata.domain.entity.SkuPack;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper
public interface SkuPackConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "packId", source = "packId")
    @Mapping(target = "palletDesc", source = "palletDesc")
    @Mapping(target = "enabled", source = "enabled")
    @Mapping(target = "remark", source = "remark")
    SkuPack toEntity(SkuPackParam param);

    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    @Mapping(target = "palletDesc", source = "palletDesc")
    @Mapping(target = "enabled", source = "enabled")
    @Mapping(target = "remark", source = "remark")
    void toEntity(SkuPackParam param, @MappingTarget SkuPack entity);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "packId", source = "packId")
    @Mapping(target = "palletDesc", source = "palletDesc")
    @Mapping(target = "enabled", source = "enabled")
    @Mapping(target = "remark", source = "remark")
    @Mapping(target = "skuPackId", source = "skuPackId")
    SkuPackRow toRow(SkuPack entity);
}
