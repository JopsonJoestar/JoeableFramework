package com.joeableframework.admin.rights;

import com.joeableframework.admin.modules.rights.authorization.SysRightsManagementPolicy;
import com.joeableframework.admin.modules.rights.authorization.SysRightsManagementPolicy.Access;
import com.joeableframework.admin.modules.rights.domain.entity.SysOrg;
import com.joeableframework.admin.modules.rights.domain.entity.SysRole;
import com.joeableframework.datascope.authorization.DataScopeEnum;
import com.joeableframework.security.principal.LoginUserDetails;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SysRightsManagementPolicyTest {

    private SysRightsManagementPolicy policy(String code, DataScopeEnum scope, boolean writable) {
        var actor = LoginUserDetails.forSession("manager", "m", "M", "id", "org", code, "Org",
                Set.of("001001001", "001002"), "manager", "001001", "Manager", Set.of());
        return new SysRightsManagementPolicy(actor, scope, writable);
    }

    private SysOrg org(String code) {
        var org = new SysOrg();
        org.setSysOrgCode(code);
        org.setEnabled(true);
        return org;
    }

    private SysRole role(String code) {
        var role = new SysRole();
        role.setSysRoleCode(code);
        role.setSysRoleId(code);
        return role;
    }

    @Test
    void intersectsBothPathsAndProtectsTheWholeGrant() {
        var policy = policy("001001", DataScopeEnum.SUBTREE, true);
        var warehouse = org("001001001");
        var operator = role("001001002001");
        var scope = DataScopeEnum.DEPARTMENT;
        assertThat(policy.access(warehouse, operator, scope, List.of())).isEqualTo(Access.MANAGEABLE);
        assertThat(policy.access(org("001002"), operator, scope, List.of())).isEqualTo(Access.HIDDEN);
        assertThat(policy.access(warehouse, role("001002"), scope, List.of())).isEqualTo(Access.HIDDEN);
        assertThat(policy.access(warehouse, role("001001"), scope, List.of())).isEqualTo(Access.READ_ONLY);
        var finance = List.of(org("001002"));
        assertThat(policy.access(warehouse, operator, scope, finance)).isEqualTo(Access.READ_ONLY);
        assertThrows(AccessDeniedException.class, () -> policy.requireManagement(warehouse, operator, scope, finance));
        assertThat(policy("001001", scope, false).access(warehouse, operator, DataScopeEnum.SELF, List.of()))
                .isEqualTo(Access.READ_ONLY);
    }

    @Test
    void extraGrantsAreExactAndAllIsOnlyDelegableAtRoot() {
        var operator = role("001001001");
        var self = policy("001001", DataScopeEnum.SELF, true);
        self.requireManagement(org("001001001"), operator, DataScopeEnum.DEPARTMENT, List.of());
        assertThat(self.access(org("001001001001"), operator, DataScopeEnum.DEPARTMENT, List.of()))
                .isEqualTo(Access.READ_ONLY);
        var all = DataScopeEnum.ALL;
        assertThat(policy("001001", all, true).access(org("001001"), operator, all, List.of()))
                .isEqualTo(Access.READ_ONLY);
        policy("001", all, true).requireManagement(org("001001"), operator, all, List.of());
    }
}
