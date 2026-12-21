package com.joeableframework.admin.common.enums;

import cn.hutool.core.lang.Assert;
import cn.hutool.core.util.EnumUtil;
import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.joeableframework.core.enums.IBaseEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum LoginEventTypeEnum implements IBaseEnum<String> {

    LOGIN_SUCCESS("LOGIN_SUCCESS", "登录成功"),
    LOGIN_FAILURE("LOGIN_FAILURE", "登录失败"),
    LOGOUT("LOGOUT", "主动登出");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static LoginEventTypeEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(LoginEventTypeEnum.class, LoginEventTypeEnum::getCode, code), "未知登录事件类型");
    }
}
