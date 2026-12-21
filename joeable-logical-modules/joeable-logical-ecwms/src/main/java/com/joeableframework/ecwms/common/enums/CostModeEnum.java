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
@SysDict(code = "COST_MODE", label = "计费模式")
public enum CostModeEnum implements IBaseEnum<String> {

    CONTAINER("CONTAINER", "柜装计费"),
    BULK("BULK", "散货计费"),
    ORDER("ORDER", "单票计费");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static CostModeEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(CostModeEnum.class, CostModeEnum::getCode, code),
                "未知计费模式");
    }
}
