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
public enum LoginReasonEnum implements IBaseEnum<String> {

    AUTHENTICATED("AUTHENTICATED", "登录成功"),
    SIGNED_OUT("SIGNED_OUT", "主动登出"),
    ACCOUNT_NOT_FOUND("ACCOUNT_NOT_FOUND", "账号不存在"),
    INVALID_PASSWORD("INVALID_PASSWORD", "密码错误"),
    ACCOUNT_DISABLED("ACCOUNT_DISABLED", "账号停用"),
    ACCOUNT_LOCKED("ACCOUNT_LOCKED", "账号锁定"),
    NO_RIGHTS("NO_RIGHTS", "无可用身份"),
    INVALID_TICKET("INVALID_TICKET", "票据无效或已过期"),
    INVALID_RIGHTS("INVALID_RIGHTS", "权限身份已失效"),
    VERSION_CONFLICT("VERSION_CONFLICT", "账号版本冲突"),
    STORAGE_UNAVAILABLE("STORAGE_UNAVAILABLE", "凭证服务不可用"),
    SYSTEM_ERROR("SYSTEM_ERROR", "系统异常");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static LoginReasonEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(LoginReasonEnum.class, LoginReasonEnum::getCode, code), "未知登录日志结果原因");
    }
}
