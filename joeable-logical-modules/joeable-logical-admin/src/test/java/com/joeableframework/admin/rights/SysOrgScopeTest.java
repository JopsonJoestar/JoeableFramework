package com.joeableframework.admin.rights;

import com.joeableframework.admin.modules.rights.authorization.SysOrgScope;
import com.joeableframework.admin.modules.rights.domain.entity.SysOrg;
import com.joeableframework.security.principal.LoginUserDetails;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.access.AccessDeniedException;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SysOrgScopeTest {

    private LoginUserDetails loginUser(String roleCode, String orgCode) {
        return LoginUserDetails.forSession("user", "account", "Name", "rights", "org", orgCode, "Org",
                Set.of("002"), "role", roleCode, "Role", Set.of());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"000", "001000", "00100", "00100A", "001\n", "００１"})
    void rejectsInvalidLoginAndTargetPathsButAllowsAdministratorDiagnosis(String code) {
        assertThrows(AccessDeniedException.class, () -> SysOrgScope.of(loginUser("001001", code)));
        var manager = SysOrgScope.of(loginUser("001001", "001"));
        var administrator = SysOrgScope.of(loginUser("001", code));
        var target = new SysOrg();
        target.setSysOrgCode(code);

        assertThat(manager.contains(code)).isFalse();
        assertThrows(AccessDeniedException.class, () -> manager.requireAccess(target, false));
        assertThat(administrator.contains(code)).isFalse();
        assertThat(administrator.contains("002")).isFalse();
        assertThat(administrator.contains("001002")).isTrue();
        administrator.requireAccess(target, true);
    }

    @Test
    void protectsCurrentOrgByStoredIdAndKeepsExtraDepartmentsOutsideManagement() {
        var scope = SysOrgScope.of(loginUser("001001", "001"));
        var org = new SysOrg();
        org.setSysOrgId("ORG");
        org.setSysOrgCode("001");
        scope.requireAccess(org, false);
        assertThrows(AccessDeniedException.class, () -> scope.requireAccess(org, true));
        assertThat(scope.contains("001".repeat(16))).isTrue();
        assertThat(scope.contains("001".repeat(17))).isFalse();
        assertThat(scope.contains("002")).isFalse();
        org.setSysOrgId("child");
        org.setSysOrgCode("001999");
        scope.requireAccess(org, true);
    }
}
