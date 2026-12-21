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
@SysDict(code = "WAVE_STATUS", label = "拣货波次状态")
public enum WaveStatusEnum implements IBaseEnum<Integer> {

    VOID(-100, "作废"),
    DRAFT(0, "暂存"),
    AUDITED(10, "已审核"),
    PICKING(50, "拣货中"),
    PICKED(100, "拣货完成");

    @EnumValue
    @JsonValue
    private final Integer code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static WaveStatusEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(WaveStatusEnum.class, WaveStatusEnum::getCode, code),
                "未知拣货波次状态");
    }
}
