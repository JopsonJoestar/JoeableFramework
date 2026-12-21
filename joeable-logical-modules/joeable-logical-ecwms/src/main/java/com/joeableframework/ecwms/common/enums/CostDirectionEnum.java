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
@SysDict(code = "COST_DIRECTION", label = "费用收支方向")
public enum CostDirectionEnum implements IBaseEnum<Integer> {

    INCOME(1, "收入"),
    EXPENSE(-1, "支出");

    @EnumValue
    @JsonValue
    private final Integer code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static CostDirectionEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(CostDirectionEnum.class, CostDirectionEnum::getCode, code),
                "未知费用收支方向");
    }
}
