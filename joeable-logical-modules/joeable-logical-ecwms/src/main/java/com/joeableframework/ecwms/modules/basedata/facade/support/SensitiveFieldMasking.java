package com.joeableframework.ecwms.modules.basedata.facade.support;

import cn.hutool.core.util.StrUtil;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;

/** 查询默认只回传尾号。编辑时省略或原样回传掩码都保留存量值。 */
public final class SensitiveFieldMasking {

    private SensitiveFieldMasking() {
    }

    public static String mask(String value) {
        if (StrUtil.isBlank(value)) {
            return null;
        }
        return value.length() <= 8 ? "****" : "****" + value.substring(value.length() - 4);
    }

    public static String merge(String original, String submitted, boolean authorized) {
        if (submitted == null || submitted.equals(mask(original))) {
            return original;
        }
        if (!authorized) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        if (submitted.contains("*")) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请录入完整号码");
        }
        return submitted;
    }
}
