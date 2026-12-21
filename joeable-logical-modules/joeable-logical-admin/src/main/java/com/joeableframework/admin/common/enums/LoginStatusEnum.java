package com.joeableframework.admin.common.enums;

import cn.hutool.core.lang.Assert;
import cn.hutool.core.util.EnumUtil;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.joeableframework.core.enums.IBaseEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum LoginStatusEnum implements IBaseEnum<String> {

    AUTHENTICATED("AUTHENTICATED", "登录成功"),
    SELECT_RIGHTS("SELECT_RIGHTS", "选择身份");

    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static LoginStatusEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(LoginStatusEnum.class, LoginStatusEnum::getCode, code), "未知登录状态");
    }
}
