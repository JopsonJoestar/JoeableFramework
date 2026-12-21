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
@SysDict(code = "CHARGE_SCOPE", label = "计费范围")
public enum ChargeScopeEnum implements IBaseEnum<String> {

    EVENT("EVENT", "按次计费"),
    JOB("JOB", "整单计费"),
    PERIOD("PERIOD", "账期计费");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static ChargeScopeEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(ChargeScopeEnum.class, ChargeScopeEnum::getCode, code),
                "未知计费范围");
    }
}
