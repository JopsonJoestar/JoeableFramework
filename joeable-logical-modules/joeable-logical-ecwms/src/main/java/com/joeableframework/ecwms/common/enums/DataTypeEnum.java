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
@SysDict(code = "DATA_TYPE", label = "数据类型")
public enum DataTypeEnum implements IBaseEnum<String> {

    STRING("STRING", "文本"),
    INTEGER("INTEGER", "整数"),
    DECIMAL("DECIMAL", "小数"),
    BOOLEAN("BOOLEAN", "布尔"),
    DATE("DATE", "日期"),
    DATETIME("DATETIME", "日期时间"),
    STRINGS("STRINGS", "文本数组"),
    DECIMALS("DECIMALS", "小数数组");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static DataTypeEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(DataTypeEnum.class, DataTypeEnum::getCode, code),
                "未知数据类型");
    }
}
