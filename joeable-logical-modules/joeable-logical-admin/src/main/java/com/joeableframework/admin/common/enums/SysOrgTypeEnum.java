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
public enum SysOrgTypeEnum {

    COMPANY("C"),
    DEPARTMENT("D");

    @EnumValue
    @JsonValue
    private final String code;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static SysOrgTypeEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(SysOrgTypeEnum.class, SysOrgTypeEnum::getCode, code), "未知组织类型");
    }
}
