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
@SysDict(code = "COST_TYPE", label = "费用单类型")
public enum CostTypeEnum implements IBaseEnum<String> {

    NORMAL("NORMAL", "正常费用"),
    ADJUSTMENT("ADJUSTMENT", "差额调整");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static CostTypeEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(CostTypeEnum.class, CostTypeEnum::getCode, code),
                "未知费用单类型");
    }
}
