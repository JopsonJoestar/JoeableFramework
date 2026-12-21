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
@SysDict(code = "LOCNER_COUNT_METHOD", label = "盘点方法")
public enum LocnerCountMethodEnum implements IBaseEnum<String> {

    OPEN("OPEN", "明盘"),
    BLIND("BLIND", "盲盘");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static LocnerCountMethodEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(LocnerCountMethodEnum.class, LocnerCountMethodEnum::getCode, code),
                "未知盘点方法");
    }
}
