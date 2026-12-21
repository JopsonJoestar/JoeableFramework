package com.joeableframework.ecwms.modules.basedata.convert;

import com.joeableframework.ecwms.modules.basedata.domain.dto.param.UnitCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.UnitUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.UnitRow;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Unit;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper
public interface UnitConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "unitCode", source = "unitCode")
    @Mapping(target = "unitName", source = "unitName")
    @Mapping(target = "unitNameEn", source = "unitNameEn")
    @Mapping(target = "unitSymbol", source = "unitSymbol")
    @Mapping(target = "unitType", source = "unitType")
    @Mapping(target = "baseUnitId", source = "baseUnitId")
    @Mapping(target = "conversionRate", source = "conversionRate")
    @Mapping(target = "decimalPlaces", source = "decimalPlaces")
    @Mapping(target = "sortNo", source = "sortNo")
    @Mapping(target = "enabled", source = "enabled")
    @Mapping(target = "remark", source = "remark")
    Unit toEntity(UnitCreateParam param);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "unitName", source = "unitName")
    @Mapping(target = "unitNameEn", source = "unitNameEn")
    @Mapping(target = "unitSymbol", source = "unitSymbol")
    @Mapping(target = "unitType", source = "unitType")
    @Mapping(target = "baseUnitId", source = "baseUnitId")
    @Mapping(target = "conversionRate", source = "conversionRate")
    @Mapping(target = "decimalPlaces", source = "decimalPlaces")
    @Mapping(target = "sortNo", source = "sortNo")
    @Mapping(target = "remark", source = "remark")
    void toEntity(UnitUpdateParam param, @MappingTarget Unit unit);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "unitName", source = "unitName")
    @Mapping(target = "unitNameEn", source = "unitNameEn")
    @Mapping(target = "unitSymbol", source = "unitSymbol", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "unitType", source = "unitType")
    @Mapping(target = "baseUnitId", source = "baseUnitId")
    @Mapping(target = "conversionRate", source = "conversionRate")
    @Mapping(target = "decimalPlaces", source = "decimalPlaces")
    void toEntity(UnitCreateParam param, @MappingTarget Unit unit);

    @Mapping(target = "createName", ignore = true)
    @Mapping(target = "updateName", ignore = true)
    UnitRow toRow(Unit unit);
}
