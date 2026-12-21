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
@SysDict(code = "EXPIRY_TYPE", label = "有效期类型")
public enum ExpiryTypeEnum implements IBaseEnum<String> {

    PRODUCTION("PRODUCTION", "按生产日期起算"),
    RECEIPT("RECEIPT", "按入库日期起算");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static ExpiryTypeEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(ExpiryTypeEnum.class, ExpiryTypeEnum::getCode, code),
                "未知有效期类型");
    }
}
