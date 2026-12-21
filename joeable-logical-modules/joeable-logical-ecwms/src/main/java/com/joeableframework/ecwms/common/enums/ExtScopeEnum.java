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
@SysDict(code = "EXT_SCOPE", label = "扩展字段作用域")
public enum ExtScopeEnum implements IBaseEnum<String> {

    PRODUCT("PRODUCT", "商品"),
    INBOUND("INBOUND", "入库单据"),
    OUTBOUND("OUTBOUND", "出库单据"),
    ITEM("ITEM", "业务明细"),
    LOAD("LOAD", "装车单");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static ExtScopeEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(ExtScopeEnum.class, ExtScopeEnum::getCode, code),
                "未知扩展字段作用域");
    }
}
