package com.joeableframework.admin.rights;

import com.joeableframework.admin.modules.rights.authorization.SysUserManagementPolicy;
import com.joeableframework.security.principal.LoginUserDetails;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SysUserManagementPolicyTest {

    private LoginUserDetails actor(String org, String role, String... permissions) {
        return LoginUserDetails.forSession("actor", "a", "A", "rights", "org", org, "Org",
                Set.of(), "role", role, "Role", Set.of(permissions));
    }

    @Test
    void requiresGlobalQualificationInRootOrganizationAndProtectsSharedAccounts() {
        String permission = SysUserManagementPolicy.MANAGE_ALL;
        var global = actor("001", "001001", permission);
        var admin = actor("001", "001");
        assertThat(SysUserManagementPolicy.canManageAccounts(global)).isTrue();
        assertThat(SysUserManagementPolicy.canManageAccounts(admin)).isTrue();
        for (var denied : List.of(actor("001001", "001001", permission), actor("001", "001001"),
                actor("001", "002", permission))) {
            assertThrows(AccessDeniedException.class, () -> SysUserManagementPolicy.requireAccountAccess(denied));
        }
        assertThat(SysUserManagementPolicy.canModify(global, "ACTOR", false)).isFalse();
        assertThat(SysUserManagementPolicy.canModify(admin, "actor", true)).isFalse();
        assertThat(SysUserManagementPolicy.canModify(global, "other", true)).isFalse();
        assertThat(SysUserManagementPolicy.canModify(admin, "other", true)).isTrue();
        assertThat(SysUserManagementPolicy.canModify(global, "other", false)).isTrue();
    }

    @Test
    void twoIdentitiesOfOneAdministratorAreNotTwoAccounts() {
        assertThrows(AccessDeniedException.class, () ->
                SysUserManagementPolicy.requireOtherAdministrator("A", List.of("a", "A")));
        SysUserManagementPolicy.requireOtherAdministrator("A", List.of("a", "B"));
    }
}
