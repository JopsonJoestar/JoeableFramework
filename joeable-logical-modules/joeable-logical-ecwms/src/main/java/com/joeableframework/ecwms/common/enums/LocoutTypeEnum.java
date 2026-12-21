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
@SysDict(code = "LOCOUT_TYPE", label = "出库类型")
public enum LocoutTypeEnum implements IBaseEnum<String> {

    CONSIGNMENT("CONSIGNMENT", "委托出库"),
    SALES("SALES", "销售出库"),
    RETURN("RETURN", "供应商退货出库"),
    TRANSFER("TRANSFER", "调拨出库"),
    CROSSDOCK("CROSSDOCK", "越库出库"),
    LOSS("LOSS", "盘亏出库"),
    OTHER("OTHER", "其他出库");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static LocoutTypeEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(LocoutTypeEnum.class, LocoutTypeEnum::getCode, code),
                "未知出库类型");
    }
}
