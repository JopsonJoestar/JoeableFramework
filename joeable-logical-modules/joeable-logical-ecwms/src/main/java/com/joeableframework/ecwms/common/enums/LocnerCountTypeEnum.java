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
@SysDict(code = "LOCNER_COUNT_TYPE", label = "盘点类型")
public enum LocnerCountTypeEnum implements IBaseEnum<String> {

    MONTHLY("MONTHLY", "月盘"),
    ANNUAL("ANNUAL", "年盘"),
    RECOUNT("RECOUNT", "复盘"),
    MOVEMENT("MOVEMENT", "异动盘");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static LocnerCountTypeEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(LocnerCountTypeEnum.class, LocnerCountTypeEnum::getCode, code),
                "未知盘点类型");
    }
}
