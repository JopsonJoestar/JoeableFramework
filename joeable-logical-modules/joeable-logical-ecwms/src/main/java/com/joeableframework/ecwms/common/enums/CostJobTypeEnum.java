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
@SysDict(code = "COST_JOB_TYPE", label = "费用作业类型")
public enum CostJobTypeEnum implements IBaseEnum<String> {

    INBOUND("INBOUND", "入库作业"),
    OUTBOUND("OUTBOUND", "出库作业"),
    MOVE("MOVE", "库存移仓");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static CostJobTypeEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(CostJobTypeEnum.class, CostJobTypeEnum::getCode, code),
                "未知费用作业类型");
    }
}
