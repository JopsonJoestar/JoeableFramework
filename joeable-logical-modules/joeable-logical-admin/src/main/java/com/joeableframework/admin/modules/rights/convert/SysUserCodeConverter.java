package com.joeableframework.admin.modules.rights.convert;

import tools.jackson.databind.util.StdConverter;

/** 仅创建账号在绑定时规范化，长度校验以处理后的账号为准。 */
public class SysUserCodeConverter extends StdConverter<String, String> {

    @Override
    public String convert(String sysUserCode) {
        return sysUserCode.strip();
    }
}
