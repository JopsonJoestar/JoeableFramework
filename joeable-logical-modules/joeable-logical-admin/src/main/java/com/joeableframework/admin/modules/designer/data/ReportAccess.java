package com.joeableframework.admin.modules.designer.data;

import com.joeableframework.security.constant.SecurityConstant;
import com.joeableframework.security.util.SecurityUtil;
import org.springframework.stereotype.Component;

/** 数据集和运行快照根据实际动作动态校验权限。 */
@Component
public class ReportAccess {
    public boolean hasPermission(String code) {
        var loginUser = SecurityUtil.requireLoginUser();
        return SecurityConstant.ADMINISTRATOR.equals(loginUser.getSysRoleCode()) || loginUser.getPermissions().contains(code);
    }

    public boolean hasAnyPermission(String... codes) {
        return java.util.Arrays.stream(codes).anyMatch(this::hasPermission);
    }
}
