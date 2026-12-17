package com.joeableframework.admin.modules.rights.authorization;

import com.joeableframework.admin.common.constant.AdminConstant;
import com.joeableframework.admin.modules.rights.domain.entity.SysOrg;
import com.joeableframework.admin.modules.rights.domain.entity.SysRole;
import com.joeableframework.datascope.authorization.DataScopeEnum;
import com.joeableframework.security.principal.LoginUserDetails;
import lombok.Getter;
import org.jspecify.annotations.Nullable;
import org.springframework.security.access.AccessDeniedException;

import java.util.Collection;

/** 决定单条身份的可见性和授予上限，不合并同账号下的其他身份。 */
@Getter
public final class SysRightsManagementPolicy {

    public enum Access { HIDDEN, READ_ONLY, MANAGEABLE }

    private final LoginUserDetails loginUser;
    private final SysOrgScope orgScope;
    private final SysRoleScope roleScope;
    private final DataScopeEnum dataScope;
    private final boolean writable;

    public SysRightsManagementPolicy(LoginUserDetails loginUser, DataScopeEnum dataScope, boolean writable) {
        this.loginUser = loginUser;
        this.roleScope = SysRoleScope.of(loginUser);
        this.orgScope = SysOrgScope.of(loginUser, roleScope);
        this.dataScope = dataScope;
        this.writable = writable;
    }

    private boolean canGrantDepartment(String code) {
        return dataScope == DataScopeEnum.ALL || dataScope == DataScopeEnum.SUBTREE
                || dataScope == DataScopeEnum.DEPARTMENT && code.equals(loginUser.getSysOrgCode())
                || loginUser.getSysOrgCodes().contains(code);
    }

    public Access access(@Nullable SysOrg org, @Nullable SysRole role, @Nullable DataScopeEnum requested,
                         Collection<SysOrg> extras) {
        if (roleScope.isAdministrator()) {
            return writable ? Access.MANAGEABLE : Access.READ_ONLY;
        }
        if (org == null || role == null || !orgScope.contains(org.getSysOrgCode())
                || !roleScope.contains(role.getSysRoleCode())) {
            return Access.HIDDEN;
        }
        if (!writable || !roleScope.canAssign(role) || requested == null) {
            return Access.READ_ONLY;
        }
        boolean allowed = switch (requested) {
            case SELF -> true;
            case DEPARTMENT -> canGrantDepartment(org.getSysOrgCode());
            case SUBTREE -> dataScope == DataScopeEnum.SUBTREE || dataScope == DataScopeEnum.ALL;
            case ALL -> dataScope == DataScopeEnum.ALL && AdminConstant.ROOT_CODE.equals(loginUser.getSysOrgCode());
        };
        if (!allowed || extras.stream().anyMatch(extra -> extra == null || !Boolean.TRUE.equals(extra.getEnabled())
                || !orgScope.contains(extra.getSysOrgCode()) || !canGrantDepartment(extra.getSysOrgCode()))) {
            return Access.READ_ONLY;
        }
        return Access.MANAGEABLE;
    }

    public void requireManagement(@Nullable SysOrg org, @Nullable SysRole role, @Nullable DataScopeEnum requested,
                                  Collection<SysOrg> extras) {
        if (access(org, role, requested, extras) != Access.MANAGEABLE) {
            throw new AccessDeniedException("身份超出当前管理范围");
        }
    }
}
