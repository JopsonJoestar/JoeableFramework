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
@SysDict(code = "SYS_RES_TYPE", label = "资源类型")
public enum SysResTypeEnum implements IBaseEnum {

    FOLDER("FOLDER", "目录", "blue"),
    MENU("MENU", "菜单", "cyan"),
    BUTTON("BUTTON", "按钮", "purple");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;
    private final String color;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static SysResTypeEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(SysResTypeEnum.class, SysResTypeEnum::getCode, code), "未知资源类型");
    }
}
