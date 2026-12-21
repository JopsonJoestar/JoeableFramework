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
@SysDict(code = "EXT_CONTROL", label = "扩展字段控件")
public enum ExtControlEnum implements IBaseEnum<String> {

    INPUT("INPUT", "单行文本"),
    TEXTAREA("TEXTAREA", "多行文本"),
    NUMBER("NUMBER", "数值"),
    DATE("DATE", "日期"),
    DATETIME("DATETIME", "日期时间"),
    SELECT("SELECT", "下拉列表"),
    RADIO("RADIO", "单选"),
    SWITCH("SWITCH", "开关");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static ExtControlEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(ExtControlEnum.class, ExtControlEnum::getCode, code),
                "未知扩展字段控件");
    }
}
