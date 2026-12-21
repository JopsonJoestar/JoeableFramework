package com.joeableframework.ecwms.common.enums;

import cn.hutool.core.lang.Assert;
import cn.hutool.core.util.EnumUtil;
import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.joeableframework.core.annotation.SysDict;
import com.joeableframework.core.enums.IBaseEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
@SysDict(code = "MEASURE_DIMENSION", label = "作业计量维度")
public enum MeasureDimensionEnum implements IBaseEnum<String> {

    PIECE("PIECE", "件数"),
    QUANTITY("QUANTITY", "数量"),
    VOLUME("VOLUME", "体积"),
    NET("NET", "净重"),
    GROSS("GROSS", "毛重");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static MeasureDimensionEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(MeasureDimensionEnum.class, MeasureDimensionEnum::getCode, code),
                "未知作业计量维度");
    }
}
