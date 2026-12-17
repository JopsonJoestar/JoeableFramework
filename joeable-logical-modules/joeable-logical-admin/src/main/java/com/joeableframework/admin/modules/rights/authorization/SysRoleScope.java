package com.joeableframework.admin.modules.rights.authorization;

import com.joeableframework.admin.modules.rights.domain.entity.SysRole;
import com.joeableframework.admin.modules.rights.hierarchy.HierarchyCodeAllocator;
import com.joeableframework.security.constant.SecurityConstant;
import com.joeableframework.security.principal.LoginUserDetails;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.security.access.AccessDeniedException;

/** 直接授权按父级主键，身份管理按固定角色路径。 */
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class SysRoleScope {

    @Getter
    private final boolean administrator;
    private final String roleId;
    private final String roleCode;

    public static SysRoleScope of(LoginUserDetails loginUser) {
        String code = loginUser.getSysRoleCode();
        if (!HierarchyCodeAllocator.isValid(code)) {
            throw new AccessDeniedException("当前角色编码异常");
        }
        return new SysRoleScope(SecurityConstant.ADMINISTRATOR.equals(code), loginUser.getSysRoleId(), code);
    }

    public boolean contains(@Nullable String code) {
        return HierarchyCodeAllocator.isValid(code) && code.startsWith(roleCode);
    }

    public boolean canAssign(SysRole role) {
        return contains(role.getSysRoleCode()) && (administrator
                || !roleCode.equals(role.getSysRoleCode()) && !roleId.equalsIgnoreCase(role.getSysRoleId()));
    }

    public boolean isDirectChild(SysRole role) {
        return roleId.equalsIgnoreCase(role.getParentId())
                && HierarchyCodeAllocator.isDirectChild(roleCode, role.getSysRoleCode());
    }
}
