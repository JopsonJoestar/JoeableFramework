package com.joeableframework.ecwms.modules.basedata.convert;

import com.joeableframework.ecwms.modules.basedata.domain.dto.result.SkuCatalogDetail;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.SkuPackSnapshot;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Pack;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Sku;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface SkuCatalogConvert {

    public SkuPackSnapshot toPack(Pack pack);

    @Mapping(target = "packs", ignore = true)
    public SkuCatalogDetail toProduct(Sku sku);
}
