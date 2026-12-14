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
import com.joeableframework.admin.modules.rights.domain.entity.SysRights;
import com.joeableframework.admin.modules.rights.domain.entity.SysUser;
import com.joeableframework.admin.modules.rights.facade.impl.SysUserFacade;
import com.joeableframework.admin.modules.rights.mapper.SysUserMapper;
import com.joeableframework.admin.modules.rights.service.ISysRightsExtraService;
import com.joeableframework.admin.modules.rights.service.ISysRightsService;
import com.joeableframework.admin.modules.rights.service.impl.SysUserService;
import com.joeableframework.admin.modules.system.session.LoginCredentialStore;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.security.principal.LoginUserDetails;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.exceptions.TooManyResultsException;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.ParameterMapping;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mapstruct.factory.Mappers;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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

    private final SysUserMapper sysUserMapper = mock(SysUserMapper.class);
    private final SysUserService service = new SysUserService();
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final LoginCredentialStore loginCredentialStore = mock(LoginCredentialStore.class);
    private final ISysRightsService sysRightsService = mock(ISysRightsService.class);
    private final SysUserFacade facade = new SysUserFacade(service, Mappers.getMapper(SysUserConvert.class),
            passwordEncoder, loginCredentialStore, sysRightsService, mock(ISysRightsExtraService.class));

    @BeforeAll
    static void initializeMapperMetadata() {
        var globalConfig = GlobalConfigUtils.defaults();
        globalConfig.getDbConfig().setUpdateStrategy(FieldStrategy.ALWAYS);
        GlobalConfigUtils.setGlobalConfig(MAPPER_CONFIGURATION, globalConfig);
        MAPPER_CONFIGURATION.addMapper(SysUserMapper.class);
        String xml = "mapper/rights/SysUserMapper.xml";
        new XMLMapperBuilder(SysUserMapper.class.getClassLoader().getResourceAsStream(xml), MAPPER_CONFIGURATION,
                xml, MAPPER_CONFIGURATION.getSqlFragments()).parse();
    }

    @BeforeEach
    void setMapper() {
        ReflectionTestUtils.setField(service, "baseMapper", sysUserMapper);
        var loginUser = LoginUserDetails.forSession("admin", "admin", "Admin", "id", "org", "001", "Org",
                Set.of(), "root", "ADMINISTRATOR", "Admin", Set.of());
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(loginUser, null, loginUser.getAuthorities()));
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getsOptionalUserByCodeAndPropagatesDuplicateResults() {
        var sysUser = new SysUser();
        var duplicate = new TooManyResultsException("Duplicate user code");
        when(sysUserMapper.selectOne(any(), eq(true))).thenReturn(sysUser).thenReturn(null).thenThrow(duplicate);

        assertThat(service.getBySysUserCode("account")).containsSame(sysUser);
        assertThat(service.getBySysUserCode("account")).isEmpty();
        assertThatThrownBy(() -> service.getBySysUserCode("account")).isSameAs(duplicate);
    }

    @Test
    void pageWithoutFiltersReturnsRowsAndTotalInRequestedOrder() {
        stubPage(condition -> {
            assertThat(condition.getSql()).contains("ORDER BY u.create_time DESC, u.sys_user_id DESC");
            assertThat(condition.getParameterMappings()).isEmpty();
        });

        var result = facade.doPageGrid(userPageQuery());

        assertThat(result.getItems()).singleElement().satisfies(row -> {
            assertThat(row.getSysUserId()).isEqualTo(USER_ID);
            assertThat(row.getSysUserName()).isEqualTo("测试用户");
            assertThat(row.getEnabled()).isFalse();
        });
        assertThat(result.getTotal()).isEqualTo(520L);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" \t", "\u3000"})
    void pageOmitsBlankAccountAndNameFilters(String blank) {
        stubPage(condition -> {
            assertThat(condition.getSql()).doesNotContain("u.sys_user_code =", "u.sys_user_name LIKE");
            assertThat(condition.getParameterMappings()).isEmpty();
        });
        var query = userPageQuery();
        query.setSysUserCode(blank);
        query.setSysUserName(blank);
        facade.doPageGrid(query);
    }

    @ParameterizedTest
    @CsvSource({"' alice ', '测试'", "'\u00a0', '\u00a0'"})
    void pageCombinesAccountNameAndDisabledFilters(String code, String name) {
        stubPage(condition -> {
            assertThat(condition.getSql()).contains("sys_user_code =", "sys_user_name LIKE", "enabled =",
                    "ORDER BY u.create_time DESC, u.sys_user_id DESC");
            assertThat(condition.getParameterMappings()).extracting(ParameterMapping::getProperty)
                    .containsExactly("query.sysUserCode", "query.sysUserName", "query.enabled");
            var parameters = MAPPER_CONFIGURATION.newMetaObject(condition.getParameterObject());
            assertThat(parameters.getValue("query.sysUserCode")).isEqualTo(code);
            assertThat(parameters.getValue("query.sysUserName")).isEqualTo(name);
        });
        var query = userPageQuery();
        query.setSysUserCode(code);
        query.setSysUserName(name);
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
        verify(sysUserMapper).selectById(USER_ID);
    }

    @Test
    void missingUserReturnsNoDetail() {
        assertThat(facade.doGetById(USER_ID)).isNull();
        verify(sysUserMapper).selectById(USER_ID);
    }

    @Test
    void missingUserDoesNotDeleteAssignmentsOrRevokeCredentials() {
        assertThat(facade.doDeleteById(USER_ID).getCode()).isEqualTo(4004);
        verify(sysUserMapper, never()).deleteById(USER_ID);
        verifyNoInteractions(sysRightsService, loginCredentialStore);
    }

    @ParameterizedTest
    @CsvSource({"0, 4004", "1, 0"})
    void deleteUsesStoredIdForAssignmentsAndCredentials(int deletedRows, int expectedCode) {
        var stored = new SysUser();
        stored.setSysUserId(USER_ID);
        when(sysUserMapper.selectById("USER-ID")).thenReturn(stored);
        when(sysUserMapper.deleteById(USER_ID)).thenReturn(deletedRows);

        var result = facade.doDeleteById("USER-ID");

        assertThat(result.getCode()).isEqualTo(expectedCode);
        assertThat(result.getData()).isNull();
        verify(sysUserMapper).deleteById(USER_ID);
        if (deletedRows > 0) {
            verify(sysRightsService).listAssignmentsBySysUserId(USER_ID);
            verify(loginCredentialStore).revokeAllByUserId(USER_ID);
        } else {
            verifyNoInteractions(sysRightsService, loginCredentialStore);
        }
    }

    @Test
    void failedAssignmentDeletionAbortsUserDeletionBeforeRevokingCredentials() {
        var stored = new SysUser();
        stored.setSysUserId(USER_ID);
        var assignment = new SysRights();
        assignment.setSysRightsId("rights");
        when(sysUserMapper.selectById(USER_ID)).thenReturn(stored);
        when(sysUserMapper.deleteById(USER_ID)).thenReturn(1);
        when(sysRightsService.listAssignmentsBySysUserId(USER_ID)).thenReturn(List.of(assignment));

        assertThatThrownBy(() -> facade.doDeleteById(USER_ID))
                .isInstanceOfSatisfying(BusinessException.class, error -> assertThat(error.getCode()).isEqualTo(5101))
                .hasMessage("删除权限身份失败");
        verifyNoInteractions(loginCredentialStore);
    }

    @Test
    void createReturnsAssignedUserIdWithoutLoadingDetails() {
        when(passwordEncoder.encode(TEST_PASSWORD)).thenReturn("encoded-password");
        when(sysUserMapper.insert(any(SysUser.class))).thenAnswer(invocation -> {
            SysUser sysUser = invocation.getArgument(0);
            assertThat(sysUser.getSysUserPwd()).isEqualTo("encoded-password");
            sysUser.setSysUserId(USER_ID);
            return 1;
        });

        var result = facade.doCreate(userCreateParam());

        assertThat(result.getCode()).isEqualTo(ResultCode.SUCCESS.getCode());
        assertThat(result.getData()).isEqualTo(USER_ID);
        verify(sysUserMapper, never()).selectById(any());
    }

    @Test
    void duplicateAccountIsRejectedBeforeInsert() {
        when(sysUserMapper.exists(any())).thenReturn(true);

        var result = facade.doCreate(userCreateParam());

        assertThat(result.getCode()).isEqualTo(ResultCode.DUPLICATE_RECORD.getCode());
        assertThat(result.getMessage()).isEqualTo("登录账号已存在");
        verify(sysUserMapper).exists(any());
        verify(sysUserMapper, never()).insert(any(SysUser.class));
    }

    @Test
    void insertingNoRowsReturnsDataWriteFailed() {
        when(passwordEncoder.encode(TEST_PASSWORD)).thenReturn("encoded-password");
        when(sysUserMapper.exists(any())).thenAnswer(invocation -> {
            LambdaQueryWrapper<SysUser> condition = invocation.getArgument(0);
            assertThat(condition.getSqlSegment()).contains("sys_user_code =").endsWith(")");
            assertThat(condition.getParamNameValuePairs().values()).containsExactly("alice");
            return false;
        });
        when(sysUserMapper.insert(any(SysUser.class))).thenReturn(0);

        var result = facade.doCreate(userCreateParam());

        assertThat(result.getCode()).isEqualTo(ResultCode.DATA_WRITE_FAILED.getCode());
        var writes = inOrder(sysUserMapper);
        writes.verify(sysUserMapper).exists(any());
        writes.verify(sysUserMapper).insert(any(SysUser.class));
    }

    @Test
    void updateReturnsNotFoundWithoutWritingForMissingUser() {
        var result = facade.doUpdateById(profileUpdate());

        assertThat(result.getCode()).isEqualTo(ResultCode.RESOURCE_NOT_FOUND.getCode());
        verify(sysUserMapper).selectById(USER_ID);
        verify(sysUserMapper, never()).updateById(any(SysUser.class));
    }

    @Test
    void updatingNoRowsReturnsVersionConflict() {
        stubStoredUser();
        when(sysUserMapper.updateById(any(SysUser.class))).thenReturn(0);

        var result = facade.doUpdateById(profileUpdate());

        assertThat(result.getCode()).isEqualTo(ResultCode.VERSION_CONFLICT.getCode());
        assertThat(result.getMessage()).isEqualTo("用户状态已变化，请刷新后重试");
        verify(sysUserMapper).selectById(USER_ID);
        verify(sysUserMapper).updateById(any(SysUser.class));
    }

    @Test
    void enabledChangeAndPasswordResetReturnNotFoundForMissingUser() {
        var enabledResult = facade.doEnabledById(disableParam());
        var resetResult = facade.doResetPwd(resetPwdParam());

        assertThat(enabledResult.getCode()).isEqualTo(ResultCode.RESOURCE_NOT_FOUND.getCode());
        assertThat(resetResult.getCode()).isEqualTo(ResultCode.RESOURCE_NOT_FOUND.getCode());
        verify(sysUserMapper, never()).update(isNull(), any());
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void profileUpdatePassesMissingVersionToMapper() {
        var sysUser = stubStoredUser();
        sysUser.setVersion(null);
        when(sysUserMapper.updateById(sysUser)).thenReturn(1);

        var result = facade.doUpdateById(profileUpdate());

        assertThat(result.getCode()).isEqualTo(ResultCode.SUCCESS.getCode());
        assertThat(result.getData()).isEqualTo(USER_ID);
        verify(sysUserMapper).updateById(sysUser);
    }

    @Test
    void disablingReturnsFalseWithoutLoadingDetails() {
        stubStoredUser();
        when(sysUserMapper.update(isNull(), any())).thenAnswer(invocation -> {
            LambdaUpdateWrapper<?> fields = invocation.getArgument(1);
            assertThat(fields.getSqlSet()).matches("enabled=[^,]+,version=version \\+ 1,update_time=[^,]+");
            assertThat(fields.getSqlSegment()).contains("sys_user_id =", "version =");
            assertThat(fields.getParamNameValuePairs().values()).contains(USER_ID, 4L, false);
            return 1;
        });

        var result = facade.doEnabledById(disableParam());

        assertThat(result.getCode()).isEqualTo(ResultCode.SUCCESS.getCode());
        assertThat(result.getData()).isFalse();
        verify(sysUserMapper).selectById(USER_ID);
        verify(loginCredentialStore).revokeAllByUserId(USER_ID);
    }

    @Test
    void changingEnabledWithNoRowsReturnsVersionConflict() {
        stubStoredUser();
        when(sysUserMapper.update(isNull(), any())).thenReturn(0);

        var result = facade.doEnabledById(disableParam());

        assertThat(result.getCode()).isEqualTo(ResultCode.VERSION_CONFLICT.getCode());
        assertThat(result.getMessage()).isEqualTo("用户状态已变化，请刷新后重试");
        verify(sysUserMapper).selectById(USER_ID);
        verifyNoInteractions(loginCredentialStore);
        verify(sysUserMapper).update(isNull(), any());
    }

    @Test
    void resetWritesPasswordHashAndReturnsEmptySuccessWithoutLoadingDetails() {
        stubStoredUser();
        when(passwordEncoder.encode(TEST_PASSWORD)).thenReturn("encoded-password");
        when(sysUserMapper.update(isNull(), any())).thenAnswer(invocation -> {
            LambdaUpdateWrapper<?> fields = invocation.getArgument(1);
            assertThat(fields.getSqlSet()).matches("sys_user_pwd=[^,]+,version=version \\+ 1,update_time=[^,]+");
            assertThat(fields.getSqlSegment()).contains("sys_user_id =", "version =");
            assertThat(fields.getParamNameValuePairs().values()).contains(USER_ID, 4L, "encoded-password");
            return 1;
        });

        var result = facade.doResetPwd(resetPwdParam());

        assertThat(result.getCode()).isEqualTo(ResultCode.SUCCESS.getCode());
        verify(loginCredentialStore).revokeAllByUserId(USER_ID);
        assertThat(result.getData()).isNull();
        verify(sysUserMapper).selectById(USER_ID);
    }

    @Test
    void resettingPwdWithNoRowsReturnsVersionConflict() {
        stubStoredUser();
        when(sysUserMapper.update(isNull(), any())).thenReturn(0);
        when(passwordEncoder.encode(TEST_PASSWORD)).thenReturn("encoded-password");

        var result = facade.doResetPwd(resetPwdParam());

        assertThat(result.getCode()).isEqualTo(ResultCode.VERSION_CONFLICT.getCode());
        verifyNoInteractions(loginCredentialStore);
        assertThat(result.getMessage()).isEqualTo("用户状态已变化，请刷新后重试");
        verify(sysUserMapper).selectById(USER_ID);
        verify(sysUserMapper).update(isNull(), any());
    }

    @Test
    void profileUpdateUsesServerVersionAndReturnsUserIdWithoutLoadingDetails() {
        var sysUser = stubStoredUser();
        sysUser.setEnabled(false);
        sysUser.setLoginFailCount(2);
        sysUser.setLastLoginIp("127.0.0.1");
        when(sysUserMapper.updateById(sysUser)).thenReturn(1);

        var result = facade.doUpdateById(profileUpdate());

        assertThat(result.getCode()).isEqualTo(ResultCode.SUCCESS.getCode());
        assertThat(result.getData()).isEqualTo(USER_ID);
        assertThat(sysUser.getVersion()).isEqualTo(4L);
        assertThat(sysUser.getSysUserName()).isEqualTo("新名称");
        assertThat(sysUser.getSysUserMobile()).isEqualTo(" \t ");
        assertThat(sysUser.getSysUserEmail()).isEmpty();
        assertThat(sysUser.getRemark()).isNull();
        assertThat(sysUser.getEnabled()).isFalse();
        assertThat(sysUser.getLoginFailCount()).isEqualTo(2);
        assertThat(sysUser.getLastLoginIp()).isEqualTo("127.0.0.1");
        verify(sysUserMapper).selectById(USER_ID);
        verify(sysUserMapper).updateById(sysUser);
    }

    @Test
    void entityUpdateSqlExcludesPasswordHashUnderAlwaysStrategy() {
        var sysUser = new SysUser();
        sysUser.setSysUserId(USER_ID);
        sysUser.setVersion(4L);
        String sql = MAPPER_CONFIGURATION.getMappedStatement(SysUserMapper.class.getName() + ".updateById")
                .getBoundSql(Map.of(Constants.ENTITY, sysUser)).getSql();

        assertThat(sql).contains("sys_user_name=?", "sys_user_mobile=?", "sys_user_email=?", "remark=?")
                .doesNotContain("sys_user_pwd", "sys_user_code", "create_id", "create_time");
    }

    @Test
    void loginUpdatesClearFailureTimestampsAndCarryForwardTheVersion() {
        var sysUser = new SysUser();
        sysUser.setSysUserId(USER_ID);
        sysUser.setVersion(4L);
        var loginTime = LocalDateTime.of(2026, 12, 11, 10, 30);
        when(sysUserMapper.update(isNull(), any())).thenAnswer(invocation -> {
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

        assertThat(service.updateLoginFailuresById(sysUser, 0, null, null)).isTrue();
        assertThat(sysUser.getVersion()).isEqualTo(5L);
        assertThat(service.updateLastLoginById(sysUser, loginTime, "127.0.0.1")).isTrue();
        assertThat(sysUser.getVersion()).isEqualTo(6L);
    }

    private SysUser stubStoredUser() {
        var sysUser = new SysUser();
        sysUser.setSysUserId(USER_ID);
        sysUser.setVersion(4L);
        sysUser.setRemark("旧备注");
        when(sysUserMapper.selectById(USER_ID)).thenReturn(sysUser);
        return sysUser;
    }

    private void stubPage(Consumer<BoundSql> conditionAssertions) {
        var sysUser = new SysUser();
        sysUser.setSysUserId(USER_ID);
        sysUser.setSysUserName("测试用户");
        sysUser.setEnabled(false);
        when(sysUserMapper.listManageablePage(any(), any(), isNull())).thenAnswer(invocation -> {
            Page<SysUser> page = invocation.getArgument(0);
            assertThat(page.getCurrent()).isEqualTo(2L);
            assertThat(page.getSize()).isEqualTo(501L);
            var parameters = new HashMap<String, Object>();
            parameters.put("query", invocation.getArgument(1));
            parameters.put("loginUser", invocation.getArgument(2));
            conditionAssertions.accept(MAPPER_CONFIGURATION.getMappedStatement(SysUserMapper.class.getName()
                    + ".listManageablePage").getBoundSql(parameters));
            page.setRecords(List.of(sysUser));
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
