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
@SysDict(code = "LOCOUT_ORDER_STATUS", label = "出库订单状态")
public enum LocoutOrderStatusEnum implements IBaseEnum<Integer> {

    VOID(-100, "作废"),
    DRAFT(0, "暂存"),
    AUDITED(10, "已审核"),
    ASSIGNING(15, "部分下达"),
    ASSIGNED(20, "下达完成");

    @EnumValue
    @JsonValue
    private final Integer code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static LocoutOrderStatusEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(LocoutOrderStatusEnum.class, LocoutOrderStatusEnum::getCode, code),
                "未知出库订单状态");
    }
}
