package com.joeableframework.ecwms.modules.locner.convert;

import com.joeableframework.ecwms.modules.locner.domain.dto.param.FrozenCreateParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.result.FrozenDetail;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerFrozen;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface LocnerFrozenConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "locnerFrozenId", source = "locnerFrozenId")
    @Mapping(target = "locnerFrozenNo", source = "locnerFrozenNo")
    @Mapping(target = "locnerFrozenType", source = "locnerFrozenType")
    @Mapping(target = "locnerFrozenStatus", source = "locnerFrozenStatus")
    @Mapping(target = "warehouseId", source = "warehouseId")
    @Mapping(target = "auditTime", source = "auditTime")
    @Mapping(target = "version", source = "version")
    @Mapping(target = "remark", source = "remark")
    @Mapping(target = "createId", source = "createId")
    @Mapping(target = "createTime", source = "createTime")
    @Mapping(target = "updateId", source = "updateId")
    @Mapping(target = "updateTime", source = "updateTime")
    @Mapping(target = "locnerCountId", source = "locnerCountId")
    FrozenDetail toDetail(LocnerFrozen head);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "warehouseId", source = "warehouseId")
    @Mapping(target = "locnerFrozenType", source = "locnerFrozenType")
    @Mapping(target = "remark", source = "remark")
    LocnerFrozen toEntity(FrozenCreateParam param);
}
