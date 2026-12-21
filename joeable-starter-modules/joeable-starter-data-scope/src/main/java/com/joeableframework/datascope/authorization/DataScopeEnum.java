package com.joeableframework.datascope.authorization;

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
@SysDict(code = "DATA_SCOPE", label = "数据范围")
public enum DataScopeEnum implements IBaseEnum<String> {

    SELF("1", "仅本人"),
    DEPARTMENT("2", "仅本部门"),
    SUBTREE("3", "本部门及下级"),
    ALL("9", "全部数据");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static DataScopeEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(DataScopeEnum.class, DataScopeEnum::getCode, code), "未知数据范围");
    }
}
