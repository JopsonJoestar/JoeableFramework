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
@SysDict(code = "PACK_LEVEL", label = "包装层级")
public enum PackLevelEnum implements IBaseEnum<String> {

    MAIN("MAIN", "主单位"),
    INNER("INNER", "内包装"),
    OUTER("OUTER", "外包装"),
    PALLET("PALLET", "托盘");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static PackLevelEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(PackLevelEnum.class, PackLevelEnum::getCode, code),
                "未知包装层级");
    }
}
