package com.joeableframework.website.admin;

import com.joeableframework.business.admin.modules.rights.convert.SysUserConvert;
import com.joeableframework.business.admin.modules.rights.domain.dto.param.SysUserCreateParam;
import com.joeableframework.business.admin.modules.rights.domain.dto.param.SysUserUpdateParam;
import com.joeableframework.business.admin.modules.rights.domain.entity.SysUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class SysUserConvertTest {

    private final SysUserConvert convert = Mappers.getMapper(SysUserConvert.class);

    @Test
    void mapsOnlyAllowedCreateFields() {
        var param = new SysUserCreateParam();
        param.setSysUserCode("  alice  ");
        param.setSysUserName("测试用户");
        param.setSysUserPwd("create-test-password");
        param.setEnabled(false);
        param.setSysUserMobile("12345");
        param.setSysUserEmail("alice@example.test");
        param.setRemark("新增备注");

        SysUser user = convert.toEntity(param);

        assertThat(user.getSysUserCode()).isEqualTo("alice");
        assertThat(user.getSysUserName()).isEqualTo("测试用户");
        assertThat(user.getEnabled()).isFalse();
        assertThat(user.getLoginFailCount()).isZero();
        assertThat(user.getSysUserMobile()).isEqualTo("12345");
        assertThat(user.getSysUserEmail()).isEqualTo("alice@example.test");
        assertThat(user.getRemark()).isEqualTo("新增备注");
        assertThat(user.getSysUserId()).isNull();
        assertThat(user.getSysUserPwd()).isNull();
        assertThat(user.getVersion()).isNull();
        assertThat(user.getDeleted()).isNull();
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

        SysUser user = convert.toEntity(param);

        assertThat(user.getEnabled()).isTrue();
        assertThat(user.getLoginFailCount()).isZero();
        assertThat(user.getSysUserMobile()).isEqualTo(value);
        assertThat(user.getSysUserEmail()).isEqualTo(value);
        assertThat(user.getRemark()).isEqualTo(value);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" \t "})
    void replacesProfileFieldsAndKeepsIdentityAndPersistenceState(String value) {
        var user = new SysUser();
        user.setSysUserId("stored-id");
        user.setSysUserCode("alice");
        user.setSysUserMobile("12345");
        user.setSysUserEmail("alice@example.test");
        user.setRemark("旧备注");
        user.setSysUserPwd("stored-hash");
        user.setEnabled(false);
        user.setLoginFailCount(4);
        user.setVersion(8L);
        user.setDeleted(0);
        var param = new SysUserUpdateParam();
        param.setSysUserId("request-id");
        param.setSysUserName("新名称");
        param.setSysUserMobile(value);
        param.setSysUserEmail(value);
        param.setRemark(value);

        convert.toEntity(param, user);

        assertThat(user.getSysUserName()).isEqualTo("新名称");
        assertThat(user.getSysUserMobile()).isEqualTo(value);
        assertThat(user.getSysUserEmail()).isEqualTo(value);
        assertThat(user.getRemark()).isEqualTo(value);
        assertThat(user.getSysUserId()).isEqualTo("stored-id");
        assertThat(user.getSysUserCode()).isEqualTo("alice");
        assertThat(user.getSysUserPwd()).isEqualTo("stored-hash");
        assertThat(user.getEnabled()).isFalse();
        assertThat(user.getLoginFailCount()).isEqualTo(4);
        assertThat(user.getVersion()).isEqualTo(8L);
        assertThat(user.getDeleted()).isZero();
    }

    @Test
    void mapsListAndDetailFields() {
        var user = new SysUser();
        user.setSysUserId("user-id");
        user.setSysUserName("测试用户");
        user.setEnabled(true);
        user.setRemark("用户详情备注");
        user.setUpdateId("operator-id");

        var row = convert.toRow(user);
        var detail = convert.toDetail(user);

        assertThat(row.getSysUserId()).isEqualTo("user-id");
        assertThat(row.getSysUserName()).isEqualTo("测试用户");
        assertThat(row.getEnabled()).isTrue();
        assertThat(detail.getSysUserId()).isEqualTo("user-id");
        assertThat(detail.getRemark()).isEqualTo("用户详情备注");
        assertThat(detail.getUpdateId()).isEqualTo("operator-id");
    }
}
