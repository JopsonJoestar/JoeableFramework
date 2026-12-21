package com.joeableframework.ecwms.modules.cost.convert;

import com.joeableframework.ecwms.modules.cost.domain.dto.param.BillManualParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.BillItemRow;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostItem;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface CostItemConvert {

    BillItemRow toRow(CostItem item);

    @Mapping(target = "costId", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "amount", ignore = true)
    @Mapping(target = "generationType", constant = "MANUAL")
    @Mapping(target = "chargeScope", constant = "EVENT")
    CostItem toEntity(BillManualParam param);

    @Mapping(target = "costItemId", ignore = true)
    @Mapping(target = "costId", ignore = true)
    @Mapping(target = "previousItemId", ignore = true)
    @Mapping(target = "revisionNo", ignore = true)
    @Mapping(target = "createId", ignore = true)
    @Mapping(target = "createTime", ignore = true)
    @Mapping(target = "updateId", ignore = true)
    @Mapping(target = "updateTime", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    @Mapping(target = "generationType", constant = "RECALCULATED")
    CostItem toAdjustment(CostItem original);
}
