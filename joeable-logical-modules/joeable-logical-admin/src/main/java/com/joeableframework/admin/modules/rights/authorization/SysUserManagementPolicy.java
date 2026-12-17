package com.joeableframework.admin.modules.rights.authorization;

import com.joeableframework.admin.common.constant.AdminConstant;
import com.joeableframework.admin.modules.rights.hierarchy.HierarchyCodeAllocator;
import com.joeableframework.security.constant.SecurityConstant;
import com.joeableframework.security.principal.LoginUserDetails;
import org.springframework.security.access.AccessDeniedException;

import java.util.Collection;

/** 全局账号操作和身份维护共享的写保护。动作权限由 Controller 单独检查。 */
public final class SysUserManagementPolicy {

    public static final String MANAGE_ALL = "Admin:Rights:SysUser:ManageAll";

    private SysUserManagementPolicy() {
    }

    public static boolean canManageAccounts(LoginUserDetails loginUser) {
        return SecurityConstant.ADMINISTRATOR.equals(loginUser.getSysRoleCode())
                || AdminConstant.ROOT_CODE.equals(loginUser.getSysOrgCode())
                && HierarchyCodeAllocator.isValid(loginUser.getSysRoleCode())
                && loginUser.getPermissions().contains(MANAGE_ALL);
    }

    public static boolean canModify(LoginUserDetails loginUser, String userId, boolean hasAdminIdentity) {
        return !loginUser.getSysUserId().equalsIgnoreCase(userId)
                && (!hasAdminIdentity || SecurityConstant.ADMINISTRATOR.equals(loginUser.getSysRoleCode()));
    }

    public static void requireAccountAccess(LoginUserDetails loginUser) {
        if (!canManageAccounts(loginUser)) {
            throw new AccessDeniedException("需要总组织的账号管理权限");
        }
    }

    public static void requireOtherAdministrator(String userId, Collection<String> activeUserIds) {
        if (activeUserIds.stream().noneMatch(id -> !userId.equalsIgnoreCase(id))) {
            throw new AccessDeniedException("必须保留至少一个有效超级管理员");
        }
    }
}
