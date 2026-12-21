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
@SysDict(code = "COST_GENERATION", label = "费用生成方式")
public enum CostGenerationEnum implements IBaseEnum<String> {

    AUTOMATIC("AUTOMATIC", "系统自动生成"),
    MANUAL("MANUAL", "人工录入"),
    RECALCULATED("RECALCULATED", "重新计费生成");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static CostGenerationEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(CostGenerationEnum.class, CostGenerationEnum::getCode, code),
                "未知费用生成方式");
    }
}
