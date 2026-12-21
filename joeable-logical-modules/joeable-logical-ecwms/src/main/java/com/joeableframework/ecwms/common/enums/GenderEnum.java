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
@SysDict(code = "GENDER", label = "性别")
public enum GenderEnum implements IBaseEnum<String> {

    UNKNOWN("0", "未知"),
    MALE("1", "男"),
    FEMALE("2", "女");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static GenderEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(GenderEnum.class, GenderEnum::getCode, code),
                "未知性别");
    }
}
