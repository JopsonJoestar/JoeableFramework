package com.joeableframework.website.ecwms;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.baomidou.mybatisplus.core.toolkit.GlobalConfigUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.admin.modules.rights.convert.SysUserConvert;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysUserCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysUserEnabledParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysUserPageQuery;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysUserResetPwdParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysUserUpdateParam;
import com.joeableframework.admin.modules.rights.domain.entity.SysUser;
import com.joeableframework.admin.modules.rights.facade.impl.SysUserFacade;
import com.joeableframework.admin.modules.rights.mapper.SysUserMapper;
import com.joeableframework.admin.modules.rights.service.impl.SysUserService;
import com.joeableframework.admin.modules.system.session.LoginSessionStore;
import com.joeableframework.core.domain.result.ResultCode;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mapstruct.factory.Mappers;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SysUserFacadeTest {

    private static final String USER_ID = "user-id";
    private static final String TEST_PASSWORD = "test-password-123";
    private static final MybatisConfiguration MAPPER_CONFIGURATION = new MybatisConfiguration();

    private final SysUserMapper mapper = mock(SysUserMapper.class);
    private final SysUserService service = new SysUserService();
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final LoginSessionStore loginSessionStore = mock(LoginSessionStore.class);
    private final SysUserFacade facade = new SysUserFacade(service, Mappers.getMapper(SysUserConvert.class),
            passwordEncoder, loginSessionStore);

    @BeforeAll
    static void initializeMapperMetadata() {
        var globalConfig = GlobalConfigUtils.defaults();
        globalConfig.getDbConfig().setUpdateStrategy(FieldStrategy.ALWAYS);
        GlobalConfigUtils.setGlobalConfig(MAPPER_CONFIGURATION, globalConfig);
        MAPPER_CONFIGURATION.addMapper(SysUserMapper.class);
    }

    @BeforeEach
    void setMapper() {
        ReflectionTestUtils.setField(service, "baseMapper", mapper);
    }

    @Test
    void loginRequiresExactlyOneAccountMatchingTheCode() {
        var first = new SysUser();
        var second = new SysUser();
        when(mapper.selectList(any())).thenReturn(List.of(first, second))
                .thenReturn(List.of(first)).thenReturn(List.of());

        assertThat(service.getBySysUserCode("account")).isEmpty();
        assertThat(service.getBySysUserCode("account")).containsSame(first);
        assertThat(service.getBySysUserCode("account")).isEmpty();
    }

    @Test
    void pageWithoutFiltersReturnsRowsAndTotalInRequestedOrder() {
        stubPage(condition -> {
            assertThat(condition.getSqlSegment().strip()).matches("ORDER BY create_time DESC,\\s*sys_user_id DESC");
            assertThat(condition.getParamNameValuePairs()).isEmpty();
        });

        var result = facade.doPageGrid(userPageQuery());

        assertThat(result.getItems()).singleElement().satisfies(row -> {
            assertThat(row.getSysUserId()).isEqualTo(USER_ID);
            assertThat(row.getSysUserName()).isEqualTo("测试用户");
            assertThat(row.getEnabled()).isFalse();
        });
        assertThat(result.getTotal()).isEqualTo(520L);
    }

    @Test
    void pageCombinesAccountNameAndDisabledFilters() {
        stubPage(condition -> {
            assertThat(condition.getSqlSegment()).contains("sys_user_code =", "sys_user_name LIKE", "enabled =")
                    .containsPattern("ORDER BY create_time DESC,\\s*sys_user_id DESC$");
            assertThat(condition.getParamNameValuePairs().values())
                    .containsExactlyInAnyOrder(" alice ", "%测试%", false);
        });
        var query = userPageQuery();
        query.setSysUserCode(" alice ");
        query.setSysUserName("测试");
        query.setEnabled(false);

        assertThat(facade.doPageGrid(query).getTotal()).isEqualTo(520L);
    }

    @Test
    void returnsDetailForStoredUser() {
        stubStoredUser();

        var detail = facade.doGetById(USER_ID);

        assertThat(detail).isNotNull();
        assertThat(detail.getSysUserId()).isEqualTo(USER_ID);
        assertThat(detail.getRemark()).isEqualTo("旧备注");
        verify(mapper).selectById(USER_ID);
    }

    @Test
    void missingUserReturnsNoDetail() {
        assertThat(facade.doGetById(USER_ID)).isNull();
        verify(mapper).selectById(USER_ID);
    }

    @ParameterizedTest
    @CsvSource({"0, 3001", "1, 0"})
    void deleteReturnsResultByAffectedRows(int deletedRows, int expectedCode) {
        when(mapper.deleteById(USER_ID)).thenReturn(deletedRows);

        var result = facade.doDeleteById(USER_ID);

        assertThat(result.getCode()).isEqualTo(expectedCode);
        assertThat(result.getData()).isNull();
        verify(mapper).deleteById(USER_ID);
        if (deletedRows > 0) {
            verify(loginSessionStore).revokeAllByUserId(USER_ID);
        } else {
            verifyNoInteractions(loginSessionStore);
        }
    }

    @Test
    void createReturnsAssignedUserIdWithoutLoadingDetails() {
        when(passwordEncoder.encode(TEST_PASSWORD)).thenReturn("encoded-password");
        when(mapper.insert(any(SysUser.class))).thenAnswer(invocation -> {
            SysUser user = invocation.getArgument(0);
            assertThat(user.getSysUserPwd()).isEqualTo("encoded-password");
            user.setSysUserId(USER_ID);
            return 1;
        });

        var result = facade.doCreate(userCreateParam());

        assertThat(result.getCode()).isEqualTo(ResultCode.SUCCESS.getCode());
        assertThat(result.getData()).isEqualTo(USER_ID);
        verify(mapper, never()).selectById(any());
    }

    @Test
    void createRejectsInvalidPasswordBeforeAccessingDatabase() {
        var param = userCreateParam();
        param.setSysUserPwd("short-pwd");

        var result = facade.doCreate(param);

        assertThat(result.getCode()).isEqualTo(ResultCode.INVALID_ARGUMENT.getCode());
        assertThat(result.getMessage()).isEqualTo("密码至少 15 个字符且 UTF-8 编码最多 72 字节");
        verifyNoInteractions(mapper, passwordEncoder);
    }

    @Test
    void createReturnsConflictForDuplicateAccountWithoutInserting() {
        when(mapper.exists(any())).thenReturn(true);

        var result = facade.doCreate(userCreateParam());

        assertThat(result.getCode()).isEqualTo(ResultCode.RESOURCE_CONFLICT.getCode());
        assertThat(result.getMessage()).isEqualTo("登录账号已存在");
        verify(mapper).exists(any());
        verify(mapper, never()).insert(any(SysUser.class));
    }

    @Test
    void insertingNoRowsReturnsInternalError() {
        when(passwordEncoder.encode(TEST_PASSWORD)).thenReturn("encoded-password");
        when(mapper.exists(any())).thenAnswer(invocation -> {
            LambdaQueryWrapper<SysUser> condition = invocation.getArgument(0);
            assertThat(condition.getSqlSegment()).contains("sys_user_code =").endsWith(")");
            assertThat(condition.getParamNameValuePairs().values()).containsExactly("alice");
            return false;
        });
        when(mapper.insert(any(SysUser.class))).thenReturn(0);

        var result = facade.doCreate(userCreateParam());

        assertThat(result.getCode()).isEqualTo(ResultCode.INTERNAL_ERROR.getCode());
        var writes = inOrder(mapper);
        writes.verify(mapper).exists(any());
        writes.verify(mapper).insert(any(SysUser.class));
    }

    @Test
    void updateReturnsNotFoundWithoutWritingForMissingUser() {
        var result = facade.doUpdateById(profileUpdate());

        assertThat(result.getCode()).isEqualTo(ResultCode.RESOURCE_NOT_FOUND.getCode());
        verify(mapper).selectById(USER_ID);
        verify(mapper, never()).updateById(any(SysUser.class));
    }

    @Test
    void updatingNoRowsReturnsConflict() {
        stubStoredUser();
        when(mapper.updateById(any(SysUser.class))).thenReturn(0);

        var result = facade.doUpdateById(profileUpdate());

        assertThat(result.getCode()).isEqualTo(ResultCode.RESOURCE_CONFLICT.getCode());
        assertThat(result.getMessage()).isEqualTo("用户状态已变化，请刷新后重试");
        verify(mapper).selectById(USER_ID);
        verify(mapper).updateById(any(SysUser.class));
    }

    @Test
    void enabledChangeAndPasswordResetReturnNotFoundForMissingUser() {
        var enabledResult = facade.doEnabledById(disableParam());
        var resetResult = facade.doResetPwd(resetPwdParam());

        assertThat(enabledResult.getCode()).isEqualTo(ResultCode.RESOURCE_NOT_FOUND.getCode());
        assertThat(resetResult.getCode()).isEqualTo(ResultCode.RESOURCE_NOT_FOUND.getCode());
        verify(mapper, never()).update(isNull(), any());
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void profileUpdatePassesMissingVersionToMapper() {
        var user = stubStoredUser();
        user.setVersion(null);
        when(mapper.updateById(user)).thenReturn(1);

        var result = facade.doUpdateById(profileUpdate());

        assertThat(result.getCode()).isEqualTo(ResultCode.SUCCESS.getCode());
        assertThat(result.getData()).isEqualTo(USER_ID);
        verify(mapper).updateById(user);
    }

    @Test
    void disablingReturnsFalseWithoutLoadingDetails() {
        stubStoredUser();
        when(mapper.update(isNull(), any())).thenAnswer(invocation -> {
            LambdaUpdateWrapper<?> fields = invocation.getArgument(1);
            assertThat(fields.getSqlSet()).matches("enabled=[^,]+,version=version \\+ 1,update_time=[^,]+");
            assertThat(fields.getSqlSegment()).contains("sys_user_id =", "version =");
            assertThat(fields.getParamNameValuePairs().values()).contains(USER_ID, 4L, false);
            return 1;
        });

        var result = facade.doEnabledById(disableParam());

        assertThat(result.getCode()).isEqualTo(ResultCode.SUCCESS.getCode());
        assertThat(result.getData()).isFalse();
        verify(mapper).selectById(USER_ID);
        verify(loginSessionStore).revokeAllByUserId(USER_ID);
    }

    @Test
    void changingEnabledWithNoRowsReturnsConflict() {
        stubStoredUser();
        when(mapper.update(isNull(), any())).thenReturn(0);

        var result = facade.doEnabledById(disableParam());

        assertThat(result.getCode()).isEqualTo(ResultCode.RESOURCE_CONFLICT.getCode());
        assertThat(result.getMessage()).isEqualTo("用户状态已变化，请刷新后重试");
        verify(mapper).selectById(USER_ID);
        verifyNoInteractions(loginSessionStore);
        verify(mapper).update(isNull(), any());
    }

    @Test
    void resetRejectsInvalidPasswordBeforeEncodingOrWriting() {
        stubStoredUser();
        var param = resetPwdParam();
        param.setSysUserPwd("short-pwd");

        var result = facade.doResetPwd(param);

        assertThat(result.getCode()).isEqualTo(ResultCode.INVALID_ARGUMENT.getCode());
        assertThat(result.getMessage()).isEqualTo("密码至少 15 个字符且 UTF-8 编码最多 72 字节");
        verify(mapper, never()).update(isNull(), any());
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void resetWritesPasswordHashAndReturnsEmptySuccessWithoutLoadingDetails() {
        stubStoredUser();
        when(passwordEncoder.encode(TEST_PASSWORD)).thenReturn("encoded-password");
        when(mapper.update(isNull(), any())).thenAnswer(invocation -> {
            LambdaUpdateWrapper<?> fields = invocation.getArgument(1);
            assertThat(fields.getSqlSet()).matches("sys_user_pwd=[^,]+,version=version \\+ 1,update_time=[^,]+");
            assertThat(fields.getSqlSegment()).contains("sys_user_id =", "version =");
            assertThat(fields.getParamNameValuePairs().values()).contains(USER_ID, 4L, "encoded-password");
            return 1;
        });

        var result = facade.doResetPwd(resetPwdParam());

        assertThat(result.getCode()).isEqualTo(ResultCode.SUCCESS.getCode());
        verify(loginSessionStore).revokeAllByUserId(USER_ID);
        assertThat(result.getData()).isNull();
        verify(mapper).selectById(USER_ID);
    }

    @Test
    void resettingPwdWithNoRowsReturnsConflict() {
        stubStoredUser();
        when(mapper.update(isNull(), any())).thenReturn(0);
        when(passwordEncoder.encode(TEST_PASSWORD)).thenReturn("encoded-password");

        var result = facade.doResetPwd(resetPwdParam());

        assertThat(result.getCode()).isEqualTo(ResultCode.RESOURCE_CONFLICT.getCode());
        verifyNoInteractions(loginSessionStore);
        assertThat(result.getMessage()).isEqualTo("用户状态已变化，请刷新后重试");
        verify(mapper).selectById(USER_ID);
        verify(mapper).update(isNull(), any());
    }

    @Test
    void profileUpdateUsesServerVersionAndReturnsUserIdWithoutLoadingDetails() {
        var user = stubStoredUser();
        user.setEnabled(false);
        user.setLoginFailCount(2);
        user.setLastLoginIp("127.0.0.1");
        when(mapper.updateById(user)).thenReturn(1);

        var result = facade.doUpdateById(profileUpdate());

        assertThat(result.getCode()).isEqualTo(ResultCode.SUCCESS.getCode());
        assertThat(result.getData()).isEqualTo(USER_ID);
        assertThat(user.getVersion()).isEqualTo(4L);
        assertThat(user.getSysUserName()).isEqualTo("新名称");
        assertThat(user.getSysUserMobile()).isEqualTo(" \t ");
        assertThat(user.getSysUserEmail()).isEmpty();
        assertThat(user.getRemark()).isNull();
        assertThat(user.getEnabled()).isFalse();
        assertThat(user.getLoginFailCount()).isEqualTo(2);
        assertThat(user.getLastLoginIp()).isEqualTo("127.0.0.1");
        verify(mapper).selectById(USER_ID);
        verify(mapper).updateById(user);
    }

    @Test
    void entityUpdateSqlExcludesPasswordHashUnderAlwaysStrategy() {
        var user = new SysUser();
        user.setSysUserId(USER_ID);
        user.setVersion(4L);
        String sql = MAPPER_CONFIGURATION.getMappedStatement(SysUserMapper.class.getName() + ".updateById")
                .getBoundSql(Map.of(Constants.ENTITY, user)).getSql();

        assertThat(sql).contains("sys_user_name=?", "sys_user_mobile=?", "sys_user_email=?", "remark=?")
                .doesNotContain("sys_user_pwd", "sys_user_code", "create_id", "create_time");
    }

    @Test
    void loginUpdatesClearFailureTimestampsAndCarryForwardTheVersion() {
        var user = new SysUser();
        user.setSysUserId(USER_ID);
        user.setVersion(4L);
        var loginTime = LocalDateTime.of(2026, 12, 11, 10, 30);
        when(mapper.update(isNull(), any())).thenAnswer(invocation -> {
            LambdaUpdateWrapper<?> fields = invocation.getArgument(1);
            assertThat(fields.getSqlSet()).matches("login_fail_count=[^,]+,login_fail_start=[^,]+,login_locked_until=[^,]+,"
                    + "version=version \\+ 1,update_time=[^,]+");
            assertThat(fields.getSqlSegment()).contains("sys_user_id =", "version =");
            assertThat(fields.getParamNameValuePairs().values()).contains(USER_ID, 4L, 0, null, null);
            return 1;
        }).thenAnswer(invocation -> {
            LambdaUpdateWrapper<?> fields = invocation.getArgument(1);
            assertThat(fields.getSqlSet()).matches("last_login_time=[^,]+,last_login_ip=[^,]+,"
                    + "version=version \\+ 1,update_time=[^,]+");
            assertThat(fields.getSqlSegment()).contains("sys_user_id =", "version =");
            assertThat(fields.getParamNameValuePairs().values()).contains(USER_ID, 5L, loginTime, "127.0.0.1");
            return 1;
        });

        assertThat(service.updateLoginFailuresById(user, 0, null, null)).isTrue();
        assertThat(user.getVersion()).isEqualTo(5L);
        assertThat(service.updateLastLoginById(user, loginTime, "127.0.0.1")).isTrue();
        assertThat(user.getVersion()).isEqualTo(6L);
    }

    private SysUser stubStoredUser() {
        var user = new SysUser();
        user.setSysUserId(USER_ID);
        user.setVersion(4L);
        user.setRemark("旧备注");
        when(mapper.selectById(USER_ID)).thenReturn(user);
        return user;
    }

    private void stubPage(Consumer<LambdaQueryWrapper<SysUser>> conditionAssertions) {
        var user = new SysUser();
        user.setSysUserId(USER_ID);
        user.setSysUserName("测试用户");
        user.setEnabled(false);
        when(mapper.selectPage(any(), any())).thenAnswer(invocation -> {
            Page<SysUser> page = invocation.getArgument(0);
            assertThat(page.getCurrent()).isEqualTo(2L);
            assertThat(page.getSize()).isEqualTo(501L);
            conditionAssertions.accept(invocation.getArgument(1));
            page.setRecords(List.of(user));
            page.setTotal(520L);
            return page;
        });
    }

    private static SysUserPageQuery userPageQuery() {
        var query = new SysUserPageQuery();
        query.setPage(2);
        query.setPageSize(501);
        return query;
    }

    private static SysUserCreateParam userCreateParam() {
        var param = new SysUserCreateParam();
        param.setSysUserCode("alice");
        param.setSysUserName("测试用户");
        param.setSysUserPwd(TEST_PASSWORD);
        return param;
    }

    private static SysUserUpdateParam profileUpdate() {
        var param = new SysUserUpdateParam();
        param.setSysUserId(USER_ID);
        param.setSysUserName("新名称");
        param.setSysUserMobile(" \t ");
        param.setSysUserEmail("");
        return param;
    }

    private static SysUserEnabledParam disableParam() {
        var param = new SysUserEnabledParam();
        param.setSysUserId(USER_ID);
        param.setEnabled(false);
        return param;
    }

    private static SysUserResetPwdParam resetPwdParam() {
        var param = new SysUserResetPwdParam();
        param.setSysUserId(USER_ID);
        param.setSysUserPwd(TEST_PASSWORD);
        return param;
    }
}
