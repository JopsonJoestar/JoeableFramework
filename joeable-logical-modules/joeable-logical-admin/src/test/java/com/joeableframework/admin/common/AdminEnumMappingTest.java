package com.joeableframework.admin.common;

import com.joeableframework.admin.common.enums.LoginEventTypeEnum;
import com.joeableframework.admin.common.enums.LoginReasonEnum;
import com.joeableframework.admin.common.enums.LoginStatusEnum;
import com.joeableframework.admin.common.enums.SysOrgTypeEnum;
import com.joeableframework.admin.common.enums.SysResImportActionEnum;
import com.joeableframework.admin.common.enums.SysResTreeEnum;
import com.joeableframework.admin.common.enums.SysResTypeEnum;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictCreateParam;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictItemCreateParam;
import com.joeableframework.admin.modules.rights.convert.SysOrgConvert;
import com.joeableframework.admin.modules.rights.convert.SysResConvert;
import com.joeableframework.admin.modules.rights.convert.SysRightsConvert;
import com.joeableframework.admin.modules.rights.convert.SysRoleConvert;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysOrgCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRightsCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRoleCreateParam;
import com.joeableframework.datascope.authorization.DataScopeEnum;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AdminEnumMappingTest {

    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void bindsOnlyExactCodesAndNeverUsesOrdinals() {
        assertThat(SysResTreeEnum.SYS_RES_WEB_TREE.getId()).isEqualTo("a646e3036b9122ee181830b8b49825f8");
        assertThat(SysResTreeEnum.SYS_RES_PDA_TREE.getId()).isEqualTo("449b0aa8ad0df48b1c901ca75aa0ddf0");
        for (SysResTreeEnum tree : SysResTreeEnum.values()) {
            assertThat(tree.name()).isEqualTo(tree.getCode());
            verifyCode(tree, tree.getCode());
        }
        for (LoginEventTypeEnum event : LoginEventTypeEnum.values()) {
            verifyCode(event, event.getCode());
        }
        for (LoginReasonEnum reason : LoginReasonEnum.values()) {
            verifyCode(reason, reason.getCode());
        }
        for (LoginStatusEnum status : LoginStatusEnum.values()) {
            verifyCode(status, status.name());
        }
        for (SysResImportActionEnum action : SysResImportActionEnum.values()) {
            verifyCode(action, action.name());
        }
        verifyCode(DataScopeEnum.SELF, "1");
        verifyCode(DataScopeEnum.DEPARTMENT, "2");
        verifyCode(DataScopeEnum.SUBTREE, "3");
        verifyCode(DataScopeEnum.ALL, "9");
        verifyCode(SysOrgTypeEnum.COMPANY, "C");
        verifyCode(SysOrgTypeEnum.DEPARTMENT, "D");
        verifyCode(SysResTypeEnum.FOLDER, "FOLDER");
        verifyCode(SysResTypeEnum.MENU, "MENU");
        verifyCode(SysResTypeEnum.BUTTON, "BUTTON");
    }

    private <T extends Enum<T>> void verifyCode(T value, String code) {
        Class<T> type = value.getDeclaringClass();
        String encoded = json.writeValueAsString(value);
        assertThat(encoded).isEqualTo("\"" + code + "\"");
        assertThat(json.readValue(encoded, type)).isSameAs(value);
        for (String invalid : List.of("0", "1", "\"unknown\"", "\" " + code + "\"")) {
            assertThrows(JacksonException.class, () -> json.readValue(invalid, type));
        }
    }

    @Test
    void rejectsWrongCaseAndEnumNamesWithOriginalMessages() {
        assertThatIllegalArgumentException().isThrownBy(() -> SysOrgTypeEnum.fromCode("c"))
                .withMessage("未知组织类型");
        assertThatIllegalArgumentException().isThrownBy(() -> SysResTypeEnum.fromCode("Menu"))
                .withMessage("未知资源类型");
        assertThatIllegalArgumentException().isThrownBy(() -> SysResTreeEnum.fromCode("sys_res_web_tree"))
                .withMessage("未知资源树编码");
        assertThrows(JacksonException.class, () -> json.readValue("\"COMPANY\"", SysOrgTypeEnum.class));
        assertThrows(JacksonException.class, () -> json.readValue("\"SYS_RES_WEB_ROOT\"", SysResTreeEnum.class));
    }

    @Test
    void appliesCreationDefaultsOnlyWhenOmitted() {
        var org = json.readValue("{}", SysOrgCreateParam.class);
        assertThat(org.getSortNo()).isNull();
        assertThat(org.getEnabled()).isNull();
        var company = Mappers.getMapper(SysOrgConvert.class).toEntity(org);
        assertThat(company.getSortNo()).isZero();
        assertThat(company.getEnabled()).isTrue();
        var role = Mappers.getMapper(SysRoleConvert.class).toEntity(json.readValue("{}", SysRoleCreateParam.class));
        assertThat(role.getSortNo()).isZero();
        assertThat(role.getEnabled()).isTrue();
        assertThat(json.readValue("{}", SysRightsCreateParam.class).getExtraOrgIds()).isNull();
        var rights = json.readValue("{\"extraOrgIds\":[]}", SysRightsCreateParam.class);
        assertThat(rights.getExtraOrgIds()).isEmpty();
        assertThat(Mappers.getMapper(SysRightsConvert.class).toEntity(rights).getEnabled()).isTrue();
        var menu = Mappers.getMapper(SysResConvert.class).toEntity(
                json.readValue("{\"enabled\":false,\"sortNo\":0}", SysResCreateParam.class));
        assertThat(menu.getEnabled()).isFalse();
        assertThat(menu.getSortNo()).isZero();
        for (Class<?> type : List.of(SysDictCreateParam.class, SysDictItemCreateParam.class,
                SysOrgCreateParam.class, SysRoleCreateParam.class, SysResCreateParam.class,
                SysRightsCreateParam.class)) {
            assertThrows(JacksonException.class, () -> json.readValue("{\"enabled\":null}", type));
            String field = type == SysRightsCreateParam.class ? "extraOrgIds" : "sortNo";
            assertThrows(JacksonException.class, () -> json.readValue("{\"" + field + "\":null}", type));
        }
    }
}
