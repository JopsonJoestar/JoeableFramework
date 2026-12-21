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
@SysDict(code = "LOCNER_COUNT_STATUS", label = "盘点状态")
public enum LocnerCountStatusEnum implements IBaseEnum<Integer> {

    VOID(-100, "作废"),
    DRAFT(0, "暂存"),
    PLANNED(10, "已计划"),
    COUNTED(50, "盘点完成"),
    COMPLETED(100, "已完成");

    @EnumValue
    @JsonValue
    private final Integer code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static LocnerCountStatusEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(LocnerCountStatusEnum.class, LocnerCountStatusEnum::getCode, code),
                "未知盘点状态");
    }
}
