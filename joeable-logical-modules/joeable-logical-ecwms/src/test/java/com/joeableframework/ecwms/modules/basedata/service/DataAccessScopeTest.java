package com.joeableframework.ecwms.modules.basedata.service;

import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.security.principal.LoginUserDetails;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class DataAccessScopeTest {

    @ParameterizedTest
    @CsvSource({
            "1,001002,me,true", "1,001002,other,false", "1,001003,me,false",
            "2,001002,other,true", "2,001002003,me,false",
            "3,001002003,other,true", "3,001003,me,false", "3,0010020,me,false",
            "1,001004,other,true", "3,001004001,me,false", "9,002,other,true",
            "invalid,001004,me,false"
    })
    void appliesCurrentIdentityAndExactExtraOrganizations(String scope, String org, String creator, boolean expected) {
        var loginUser = LoginUserDetails.forSession("me", "code", "测试", "identity", "org",
                "001002", "本部门", Set.of("001004"), "role", "002", "测试岗", Set.of(), scope);
        assertThat(DataAccessScope.visible(loginUser, org, creator)).isEqualTo(expected);
    }
}
