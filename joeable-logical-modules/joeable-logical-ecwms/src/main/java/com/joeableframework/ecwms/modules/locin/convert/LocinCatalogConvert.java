package com.joeableframework.ecwms.modules.locin.convert;

import com.joeableframework.ecwms.modules.basedata.domain.entity.Pack;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Sku;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.LocinPack;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.LocinProduct;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface LocinCatalogConvert {

    LocinPack toPack(Pack pack);

    @Mapping(target = "packs", ignore = true)
    LocinProduct toProduct(Sku sku);
}
