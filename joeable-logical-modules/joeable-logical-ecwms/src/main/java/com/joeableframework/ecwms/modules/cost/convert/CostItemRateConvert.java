package com.joeableframework.ecwms.modules.cost.convert;

import com.joeableframework.ecwms.modules.cost.domain.dto.result.BillManualOption;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.BillTrace;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostItemRate;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostRate;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface CostItemRateConvert {

    BillTrace toTrace(CostItemRate snapshot, String sourceJson);

    BillManualOption toManualOption(CostRate rate);

    @Mapping(target = "costItemRateId", ignore = true)
    @Mapping(target = "costItemId", ignore = true)
    @Mapping(target = "createId", ignore = true)
    @Mapping(target = "createTime", ignore = true)
    CostItemRate toAdjustment(CostItemRate original);
}
