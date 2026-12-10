package com.joeableframework.business.admin.common.enums;

import cn.hutool.crypto.digest.DigestUtil;
import lombok.Getter;

@Getter
public enum SysResTreeEnum {

    WEBSITE("website", "网页后台"),
    PDA("pda", "PDA");

    private final String code;
    private final String label;
    private final String id;

    SysResTreeEnum(String code, String label) {
        this.code = code;
        this.label = label;
        this.id = DigestUtil.md5Hex(code);
    }
}
