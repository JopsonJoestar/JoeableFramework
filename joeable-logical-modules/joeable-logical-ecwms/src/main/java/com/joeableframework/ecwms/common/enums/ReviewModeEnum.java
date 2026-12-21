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
@SysDict(code = "REVIEW_MODE", label = "复核方式")
public enum ReviewModeEnum implements IBaseEnum<String> {

    AUTO("AUTO", "自动复核"),
    PACKING("PACKING", "打包复核");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static ReviewModeEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(ReviewModeEnum.class, ReviewModeEnum::getCode, code),
                "未知复核方式");
    }
}
