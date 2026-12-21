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
@SysDict(code = "UNIT_TYPE", label = "计量单位类型")
public enum UnitTypeEnum implements IBaseEnum<String> {

    Q("Q", "数量"),
    W("W", "重量"),
    A("A", "面积"),
    V("V", "体积"),
    L("L", "长度"),
    O("O", "其他");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static UnitTypeEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(UnitTypeEnum.class, UnitTypeEnum::getCode, code),
                "未知计量单位类型");
    }
}
