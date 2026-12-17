package com.joeableframework.website.ecwms.config;

import com.joeableframework.datascope.authorization.DataScopeEnum;
import com.joeableframework.security.principal.LoginUserDetails;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class EcwmsDataScopeConfigurationTest {

    private LoginUserDetails identity(String scope) {
        return LoginUserDetails.forSession("user", "code", "Name", "rights", "org", "001", "Org",
                Set.of("001002"), "role", "001001", "Role", Set.of(), scope);
    }

    @Test
    void resolvesOnlyTheSelectedIdentityAndDeniesMissingOrUnknownCodes() {
        var provider = new EcwmsDataScopeConfiguration().dataScopeProvider();
        for (var scope : DataScopeEnum.values()) {
            var actor = identity(scope.getCode());
            assertThat(provider.resolve("query", actor)).isEqualTo(scope);
            assertThat(provider.resolveExtraOrgCodes("query", actor)).containsExactly("001002");
        }
        assertThat(provider.resolve("query", identity("99"))).isNull();
        assertThat(provider.resolve("query", LoginUserDetails.forSession("user", "code", "Name"))).isNull();
    }
}
