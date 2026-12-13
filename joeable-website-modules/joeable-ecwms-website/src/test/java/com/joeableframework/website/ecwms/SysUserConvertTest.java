package com.joeableframework.website.ecwms;

import com.joeableframework.admin.modules.rights.convert.SysUserConvert;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysUserCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysUserUpdateParam;
import com.joeableframework.admin.modules.rights.domain.entity.SysUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mapstruct.factory.Mappers;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

class SysUserConvertTest {

    private final SysUserConvert sysUserConvert = Mappers.getMapper(SysUserConvert.class);

    @Test
    void mapsOnlyAllowedCreateFields() {
        var param = JsonMapper.builder().build().readValue("""
                {"sysUserCode":"  alice  "}
                """, SysUserCreateParam.class);
        param.setSysUserName("测试用户");
        param.setSysUserPwd("create-test-password");
        param.setEnabled(false);
        param.setSysUserMobile("12345");
        param.setSysUserEmail("alice@example.test");
        param.setRemark("新增备注");

        SysUser sysUser = sysUserConvert.toEntity(param);

        assertThat(sysUser.getSysUserCode()).isEqualTo("alice");
        assertThat(sysUser.getSysUserName()).isEqualTo("测试用户");
        assertThat(sysUser.getEnabled()).isFalse();
        assertThat(sysUser.getLoginFailCount()).isZero();
        assertThat(sysUser.getSysUserMobile()).isEqualTo("12345");
        assertThat(sysUser.getSysUserEmail()).isEqualTo("alice@example.test");
        assertThat(sysUser.getRemark()).isEqualTo("新增备注");
        assertThat(sysUser.getSysUserId()).isNull();
        assertThat(sysUser.getSysUserPwd()).isNull();
        assertThat(sysUser.getVersion()).isNull();
        assertThat(sysUser.getDeleted()).isNull();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" \t "})
    void mapsCreateDefaultsAndPreservesOptionalProfileValues(String value) {
        var param = new SysUserCreateParam();
        param.setSysUserCode("alice");
        param.setSysUserName("测试用户");
        param.setSysUserMobile(value);
        param.setSysUserEmail(value);
        param.setRemark(value);

        SysUser sysUser = sysUserConvert.toEntity(param);

        assertThat(sysUser.getEnabled()).isTrue();
        assertThat(sysUser.getLoginFailCount()).isZero();
        assertThat(sysUser.getSysUserMobile()).isEqualTo(value);
        assertThat(sysUser.getSysUserEmail()).isEqualTo(value);
        assertThat(sysUser.getRemark()).isEqualTo(value);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" \t "})
    void replacesProfileFieldsAndKeepsIdentityAndPersistenceState(String value) {
        var sysUser = new SysUser();
        sysUser.setSysUserId("stored-id");
        sysUser.setSysUserCode("alice");
        sysUser.setSysUserMobile("12345");
        sysUser.setSysUserEmail("alice@example.test");
        sysUser.setRemark("旧备注");
        sysUser.setSysUserPwd("stored-hash");
        sysUser.setEnabled(false);
        sysUser.setLoginFailCount(4);
        sysUser.setVersion(8L);
        sysUser.setDeleted(0);
        var param = new SysUserUpdateParam();
        param.setSysUserId("request-id");
        param.setSysUserName("新名称");
        param.setSysUserMobile(value);
        param.setSysUserEmail(value);
        param.setRemark(value);

        sysUserConvert.toEntity(param, sysUser);

        assertThat(sysUser.getSysUserName()).isEqualTo("新名称");
        assertThat(sysUser.getSysUserMobile()).isEqualTo(value);
        assertThat(sysUser.getSysUserEmail()).isEqualTo(value);
        assertThat(sysUser.getRemark()).isEqualTo(value);
        assertThat(sysUser.getSysUserId()).isEqualTo("stored-id");
        assertThat(sysUser.getSysUserCode()).isEqualTo("alice");
        assertThat(sysUser.getSysUserPwd()).isEqualTo("stored-hash");
        assertThat(sysUser.getEnabled()).isFalse();
        assertThat(sysUser.getLoginFailCount()).isEqualTo(4);
        assertThat(sysUser.getVersion()).isEqualTo(8L);
        assertThat(sysUser.getDeleted()).isZero();
    }

    @Test
    void mapsListAndDetailFields() {
        var sysUser = new SysUser();
        sysUser.setSysUserId("user-id");
        sysUser.setSysUserName("测试用户");
        sysUser.setEnabled(true);
        sysUser.setRemark("用户详情备注");
        sysUser.setUpdateId("operator-id");

        var row = sysUserConvert.toRow(sysUser);
        var detail = sysUserConvert.toDetail(sysUser);

        assertThat(row.getSysUserId()).isEqualTo("user-id");
        assertThat(row.getSysUserName()).isEqualTo("测试用户");
        assertThat(row.getEnabled()).isTrue();
        assertThat(detail.getSysUserId()).isEqualTo("user-id");
        assertThat(detail.getRemark()).isEqualTo("用户详情备注");
        assertThat(detail.getUpdateId()).isEqualTo("operator-id");
    }
}
