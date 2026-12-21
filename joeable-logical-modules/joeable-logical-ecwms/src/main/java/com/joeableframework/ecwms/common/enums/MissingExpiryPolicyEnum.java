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
@SysDict(code = "MISSING_EXPIRY_POLICY", label = "缺失有效期处理策略")
public enum MissingExpiryPolicyEnum implements IBaseEnum<String> {

    REJECT("REJECT", "排除"),
    LAST("LAST", "排最后");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static MissingExpiryPolicyEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(MissingExpiryPolicyEnum.class, MissingExpiryPolicyEnum::getCode, code),
                "未知缺失有效期处理策略");
    }
}
