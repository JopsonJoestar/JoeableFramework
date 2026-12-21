package com.joeableframework.admin.common.enums;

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
@SysDict(code = "SYS_ORG_TYPE", label = "组织类型")
public enum SysOrgTypeEnum implements IBaseEnum<String> {

    COMPANY("C", "公司", SysDictColorEnum.BLUE.getCode()),
    DEPARTMENT("D", "部门", SysDictColorEnum.CYAN.getCode());

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;
    private final String color;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static SysOrgTypeEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(SysOrgTypeEnum.class, SysOrgTypeEnum::getCode, code), "未知组织类型");
    }
}
