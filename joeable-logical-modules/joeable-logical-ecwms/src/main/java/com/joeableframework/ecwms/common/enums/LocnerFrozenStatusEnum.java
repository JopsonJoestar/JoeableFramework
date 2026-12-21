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
@SysDict(code = "LOCNER_FROZEN_STATUS", label = "冻结状态")
public enum LocnerFrozenStatusEnum implements IBaseEnum<Integer> {

    VOID(-100, "作废"),
    DRAFT(0, "暂存"),
    FROZEN(50, "已冻结"),
    RELEASING(80, "部分解冻"),
    RELEASED(100, "已全部解冻");

    @EnumValue
    @JsonValue
    private final Integer code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static LocnerFrozenStatusEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(LocnerFrozenStatusEnum.class, LocnerFrozenStatusEnum::getCode, code),
                "未知冻结状态");
    }
}
