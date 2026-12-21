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
@SysDict(code = "COST_FORMULA", label = "计价方式")
public enum CostFormulaEnum implements IBaseEnum<String> {

    STANDARD("STANDARD", "普通计价"),
    FIXED("FIXED", "固定金额"),
    TIER("TIER", "整量阶梯"),
    PROGRESSIVE("PROGRESSIVE", "分段累进");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static CostFormulaEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(CostFormulaEnum.class, CostFormulaEnum::getCode, code),
                "未知计价方式");
    }
}
