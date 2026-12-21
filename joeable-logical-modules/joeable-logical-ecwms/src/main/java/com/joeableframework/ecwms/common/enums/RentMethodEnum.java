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
@SysDict(code = "RENT_METHOD", label = "仓租计量方式")
public enum RentMethodEnum implements IBaseEnum<String> {

    CLOSING("CLOSING", "日末结存"),
    OCCUPIED("OCCUPIED", "当日占用"),
    PEAK("PEAK", "日内峰值");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static RentMethodEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(RentMethodEnum.class, RentMethodEnum::getCode, code),
                "未知仓租计量方式");
    }
}
