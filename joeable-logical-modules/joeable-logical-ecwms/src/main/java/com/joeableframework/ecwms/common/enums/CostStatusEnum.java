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
@SysDict(code = "COST_STATUS", label = "费用单状态")
public enum CostStatusEnum implements IBaseEnum<Integer> {

    VOID(-100, "作废"),
    DRAFT(0, "暂存"),
    AUDITED(10, "已审核"),
    PENDING(20, "待客户确认"),
    DISPUTED(30, "客户异议"),
    CONFIRMED(100, "对账完成");

    @EnumValue
    @JsonValue
    private final Integer code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static CostStatusEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(CostStatusEnum.class, CostStatusEnum::getCode, code),
                "未知费用单状态");
    }
}
