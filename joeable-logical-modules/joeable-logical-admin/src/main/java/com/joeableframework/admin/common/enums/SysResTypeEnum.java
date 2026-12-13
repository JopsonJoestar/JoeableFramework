package com.joeableframework.admin.common.enums;

import cn.hutool.core.lang.Assert;
import cn.hutool.core.util.EnumUtil;
import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum SysResTypeEnum {

    FOLDER("FOLDER"),
    MENU("MENU"),
    BUTTON("BUTTON");

    @EnumValue
    @JsonValue
    private final String code;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static SysResTypeEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(SysResTypeEnum.class, SysResTypeEnum::getCode, code), "未知资源类型");
    }
}
