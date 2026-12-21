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
@SysDict(code = "WARE_ZONE_MODE", label = "库区属性")
public enum WareZoneModeEnum implements IBaseEnum<String> {

    GENERAL("GENERAL", "普通"),
    BONDED("BONDED", "保税");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static WareZoneModeEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(WareZoneModeEnum.class, WareZoneModeEnum::getCode, code),
                "未知库区属性");
    }
}
