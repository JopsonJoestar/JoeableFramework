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
@SysDict(code = "MINIMUM_CYCLE", label = "仓租保底周期")
public enum MinimumCycleEnum implements IBaseEnum<String> {

    DAILY("DAILY", "按日"),
    PERIOD("PERIOD", "按账期");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static MinimumCycleEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(MinimumCycleEnum.class, MinimumCycleEnum::getCode, code),
                "未知仓租保底周期");
    }
}
