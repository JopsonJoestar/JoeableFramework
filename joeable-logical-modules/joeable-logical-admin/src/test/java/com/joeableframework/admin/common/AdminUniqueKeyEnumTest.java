package com.joeableframework.admin.common;

import com.joeableframework.admin.common.enums.AdminUniqueKeyEnum;
import com.joeableframework.core.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.dao.DuplicateKeyException;

import java.sql.SQLException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AdminUniqueKeyEnumTest {

    @ParameterizedTest
    @CsvSource({
            "USER_CODE, uk_sys_user_code_deleted, 4102",
            "ROLE_CODE, uk_sys_role_code_deleted, 4109",
            "ORG_CODE, uk_sys_org_code_deleted, 4109",
            "RIGHTS, uk_sys_rights_user_org_role_deleted, 4102",
            "RIGHTS_EXTRA, uk_sys_rights_extra_rights_org_deleted, 4102",
            "RES_ROUTE_NAME, uk_sys_res_app_route_name_deleted, 4102",
            "RES_PERMISSION, uk_sys_res_permission_deleted, 4102",
            "ROLE_AUTH, uk_sys_role_auth_role_res_deleted, 4109",
            "DICT_CODE, uk_sys_dict_code_deleted, 4102",
            "DICT_ITEM_CODE, uk_sys_dict_item_dict_code_deleted, 4102"
    })
    void translatesOnlyTheExpectedConstraint(AdminUniqueKeyEnum key, String index, int code) {
        for (String prefix : List.of("", "t.", "db.t.")) {
            var cause = new SQLException("Duplicate entry 'value-0' for key '" + prefix + index + "'", "23000", 1062);
            var failure = new DuplicateKeyException("insert", cause);
            assertThat(AdminUniqueKeyEnum.values()).filteredOn(candidate -> candidate.matches(failure))
                    .containsExactly(key);
            var error = assertThrows(BusinessException.class, () -> key.write(() -> {
                throw failure;
            }));
            assertThat(error.getCode()).isEqualTo(code);
            assertThat(error.getMessage()).isEqualTo(key.getMessage());
        }
    }

    @Test
    void preservesWriteResultAndUnrecognizedFailures() {
        var key = AdminUniqueKeyEnum.ROLE_CODE;
        assertThat(key.write(() -> true)).isTrue();
        assertThat(key.write(() -> false)).isFalse();
        for (var cause : List.of(
                new SQLException("Duplicate entry 'x' for key 'uk_sys_role_code_deleted'", "23000", 999),
                new SQLException("Duplicate entry 'uk_sys_role_code_deleted' for key 'PRIMARY'", "23000", 1062),
                new SQLException("Duplicate entry 'x' for key 'uk_sys_role_code'", "23000", 1062),
                new SQLException(null, "23000", 1062),
                new IllegalStateException("unknown"))) {
            var failure = new DuplicateKeyException("insert", cause);
            assertThat(assertThrows(DuplicateKeyException.class, () -> key.write(() -> {
                throw failure;
            }))).isSameAs(failure);
        }
    }
}
