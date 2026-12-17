package com.joeableframework.admin.modules.rights.authorization;

import com.joeableframework.admin.common.constant.AdminConstant;
import com.joeableframework.admin.modules.rights.domain.entity.SysOrg;
import com.joeableframework.admin.modules.rights.hierarchy.HierarchyCodeAllocator;
import com.joeableframework.security.principal.LoginUserDetails;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.security.access.AccessDeniedException;

/** 当前身份的组织管理范围。额外组织只扩展业务数据范围。 */
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class SysOrgScope {

    @Getter
    private final boolean administrator;
    private final String loginOrgId;
    private final String loginOrgCode;

    public static SysOrgScope of(LoginUserDetails loginUser) {
        return of(loginUser, SysRoleScope.of(loginUser));
    }

    static SysOrgScope of(LoginUserDetails loginUser, SysRoleScope roleScope) {
        boolean administrator = roleScope.isAdministrator();
        if (!administrator && !HierarchyCodeAllocator.isValid(loginUser.getSysOrgCode())) {
            throw new AccessDeniedException("当前组织编码异常");
        }
        return new SysOrgScope(administrator, loginUser.getSysOrgId(), loginUser.getSysOrgCode());
    }

    /** 分配身份时，超级管理员也只能使用有效的组织路径。 */
    public boolean contains(@Nullable String sysOrgCode) {
        return HierarchyCodeAllocator.isValid(sysOrgCode) && (administrator || sysOrgCode.startsWith(loginOrgCode));
    }

    /** 组织维护允许超级管理员排查和停用编码异常的历史组织。 */
    public void requireAccess(SysOrg sysOrg, boolean protectCurrent) {
        if (protectCurrent && AdminConstant.ROOT_CODE.equals(sysOrg.getSysOrgCode())) {
            throw new AccessDeniedException("总组织受保护");
        }
        if (!administrator && (!contains(sysOrg.getSysOrgCode())
                || protectCurrent && loginOrgId.equalsIgnoreCase(sysOrg.getSysOrgId()))) {
            throw new AccessDeniedException("无权维护该组织");
        }
    }
}
