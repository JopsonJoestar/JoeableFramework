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
@SysDict(code = "CUSTOMER_TYPE", label = "客户类型")
public enum CustomerTypeEnum implements IBaseEnum<String> {

    ENTRUSTER("ENTRUSTER", "委托人"),
    SHIPPER("SHIPPER", "货主"),
    SUPPLIER("SUPPLIER", "供应商"),
    CARRIER("CARRIER", "承运商"),
    PROVIDER("PROVIDER", "服务商");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static CustomerTypeEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(CustomerTypeEnum.class, CustomerTypeEnum::getCode, code),
                "未知客户类型");
    }
}
