package com.joeableframework.ecwms.modules.locner.convert;

import com.joeableframework.ecwms.modules.locner.domain.dto.param.MoveCreateParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.MoveInstantParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.MoveUpdateParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.result.MoveDetail;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerMove;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper
public interface LocnerMoveConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "locnerMoveId", source = "locnerMoveId")
    @Mapping(target = "locnerMoveNo", source = "locnerMoveNo")
    @Mapping(target = "locnerMoveType", source = "locnerMoveType")
    @Mapping(target = "locnerMoveStatus", source = "locnerMoveStatus")
    @Mapping(target = "warehouseId", source = "warehouseId")
    @Mapping(target = "auditTime", source = "auditTime")
    @Mapping(target = "version", source = "version")
    @Mapping(target = "remark", source = "remark")
    @Mapping(target = "createId", source = "createId")
    @Mapping(target = "createTime", source = "createTime")
    @Mapping(target = "updateId", source = "updateId")
    @Mapping(target = "updateTime", source = "updateTime")
    @Mapping(target = "instant", source = "instant")
    @Mapping(target = "cancelReason", source = "cancelReason")
    MoveDetail toDetail(LocnerMove head);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "warehouseId", source = "warehouseId")
    @Mapping(target = "locnerMoveType", source = "locnerMoveType")
    @Mapping(target = "remark", source = "remark")
    LocnerMove toEntity(MoveCreateParam param);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "warehouseId", source = "warehouseId")
    @Mapping(target = "locnerMoveType", source = "locnerMoveType")
    @Mapping(target = "remark", source = "remark")
    LocnerMove toEntity(MoveInstantParam param);

    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    @Mapping(target = "locnerMoveType", source = "locnerMoveType")
    @Mapping(target = "remark", source = "remark")
    void toEntity(MoveUpdateParam param, @MappingTarget LocnerMove move);
}
