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
@SysDict(code = "RENT_START", label = "免租起算方式")
public enum RentStartEnum implements IBaseEnum<String> {

    RECEIPT("RECEIPT", "收货当日起算"),
    NEXT("NEXT", "收货次日起算");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static RentStartEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(RentStartEnum.class, RentStartEnum::getCode, code),
                "未知免租起算方式");
    }
}
