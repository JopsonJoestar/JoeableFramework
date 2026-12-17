package com.joeableframework.admin.rights;

import com.joeableframework.admin.modules.rights.authorization.SysRoleScope;
import com.joeableframework.admin.modules.rights.domain.entity.SysRole;
import com.joeableframework.security.principal.LoginUserDetails;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SysRoleScopeTest {

    private SysRoleScope scope(String code) {
        return SysRoleScope.of(LoginUserDetails.forSession("actor", "a", "A", "rights", "org", "001001",
                "Org", Set.of(), "current", code, "Role", Set.of()));
    }

    @Test
    void separatesAssignableDescendantsFromDirectResourceRecipients() {
        var scope = scope("001001");
        var target = new SysRole();
        target.setSysRoleId("child");
        target.setParentId("CURRENT");
        target.setSysRoleCode("001001002");
        assertThat(scope.isDirectChild(target)).isTrue();
        assertThat(scope.canAssign(target)).isTrue();
        target.setSysRoleCode("001001002001");
        assertThat(scope.isDirectChild(target)).isFalse();
        assertThat(scope.canAssign(target)).isTrue();
        target.setSysRoleCode("001001");
        assertThat(scope.contains(target.getSysRoleCode())).isTrue();
        assertThat(scope.canAssign(target)).isFalse();
        for (String outside : List.of("001", "001002", "001001000", "002")) {
            assertThat(scope.contains(outside)).isFalse();
        }
        assertThrows(AccessDeniedException.class, () -> scope("002"));
        assertThat(scope("001").isAdministrator()).isTrue();
    }
}
