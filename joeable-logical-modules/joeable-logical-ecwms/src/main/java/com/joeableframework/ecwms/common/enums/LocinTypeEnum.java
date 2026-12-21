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
@SysDict(code = "LOCIN_TYPE", label = "入库类型")
public enum LocinTypeEnum implements IBaseEnum<String> {

    CONSIGNMENT("CONSIGNMENT", "委托入库"),
    PURCHASE("PURCHASE", "采购入库"),
    TRANSFER("TRANSFER", "调拨入库"),
    RETURN("RETURN", "销售/售后退货入库"),
    CROSSDOCK("CROSSDOCK", "越库入库"),
    GAIN("GAIN", "盘盈入库"),
    OTHER("OTHER", "其他入库");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static LocinTypeEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(LocinTypeEnum.class, LocinTypeEnum::getCode, code),
                "未知入库类型");
    }
}
