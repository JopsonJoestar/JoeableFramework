package com.joeableframework.admin.rights;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.baomidou.mybatisplus.core.toolkit.GlobalConfigUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.admin.modules.rights.convert.SysUserConvert;
import com.joeableframework.admin.modules.rights.credential.AccountCredentialRevoker;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysUserCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysUserEnabledParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysUserPageQuery;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysUserResetPwdParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysUserUpdateParam;
import com.joeableframework.admin.modules.rights.domain.entity.SysRights;
import com.joeableframework.admin.modules.rights.domain.entity.SysRightsExtra;
import com.joeableframework.admin.modules.rights.domain.entity.SysUser;
import com.joeableframework.admin.modules.rights.event.SysUserDisplayChanged;
import com.joeableframework.admin.modules.rights.facade.ISysUserFacade;
import com.joeableframework.admin.modules.rights.facade.impl.SysUserFacade;
import com.joeableframework.admin.modules.rights.mapper.SysUserMapper;
import com.joeableframework.admin.modules.rights.service.ISysRightsExtraService;
import com.joeableframework.admin.modules.rights.service.ISysRightsService;
import com.joeableframework.admin.modules.rights.service.impl.SysUserService;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.core.exception.ServiceUnavailableException;
import com.joeableframework.security.principal.LoginUserDetails;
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
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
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
    private final SysUserService service = new SysUserService(Mappers.getMapper(SysUserConvert.class));
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final AccountCredentialRevoker accountCredentialRevoker = mock(AccountCredentialRevoker.class);
    private final ISysRightsService sysRightsService = mock(ISysRightsService.class);
    private final ISysRightsExtraService sysRightsExtraService = mock(ISysRightsExtraService.class);
    private final SysUserFacade facade = new SysUserFacade(service, Mappers.getMapper(SysUserConvert.class),
            passwordEncoder, accountCredentialRevoker, sysRightsService, sysRightsExtraService, events);

    @BeforeAll
    static void initializeMapperMetadata() {
        var globalConfig = GlobalConfigUtils.defaults();
        globalConfig.getDbConfig().setUpdateStrategy(FieldStrategy.ALWAYS);
        GlobalConfigUtils.setGlobalConfig(MAPPER_CONFIGURATION, globalConfig);
        MAPPER_CONFIGURATION.addMapper(SysUserMapper.class);
    }

    @BeforeEach
    void setMapper() {
        ReflectionTestUtils.setField(service, "baseMapper", sysUserMapper);
        when(sysRightsService.lockActiveAdministratorUserIds()).thenReturn(List.of("admin"));
        var loginUser = LoginUserDetails.forSession("admin", "admin", "Admin", "id", "org", "001", "Org",
                Set.of(), "root", "001", "Admin", Set.of());
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(loginUser, null, loginUser.getAuthorities()));
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void loadsOnlyDisplayColumnsOnceForDistinctNonEmptyIds() {
        assertThat(service.listDisplayByIds(Arrays.asList(null, "", " "))).isEmpty();
        verifyNoInteractions(sysUserMapper);
        var user = new SysUser();
        user.setSysUserId(USER_ID);
        user.setSysUserCode("account");
        user.setSysUserName("Name");
        user.setEnabled(false);
        when(sysUserMapper.selectList(any())).thenAnswer(call -> {
            LambdaQueryWrapper<SysUser> query = call.getArgument(0);
            assertThat(query.getSqlSelect()).isEqualTo("sys_user_id,sys_user_code,sys_user_name");
            assertThat(query.getSqlSegment()).contains("sys_user_id IN");
            assertThat(query.getParamNameValuePairs().values()).containsExactlyInAnyOrder(USER_ID, "other");
            return List.of(user);
        });
        var users = service.listDisplayByIds(Arrays.asList(USER_ID, "USER-ID", null, "other", ""));
        assertThat(users).singleElement().extracting("sysUserId", "sysUserCode", "sysUserName")
                .containsExactly(USER_ID, "account", "Name");
        verify(sysUserMapper).selectList(any());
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
    void ordinaryManagerOnlyReadsBasicAccountInformation() {
        var loginUser = LoginUserDetails.forSession("manager", "account", "Manager", "rights", "org", "001", "Org",
                Set.of("001002"), "role", "001001", "Manager", Set.of());
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(loginUser, null, loginUser.getAuthorities()));
        var query = userPageQuery();
        stubPage(sql -> assertThat(sql.getSql()).contains("create_time")
                .doesNotContain("sys_user_pwd", "sys_user_mobile", "sys_user_email", "last_login_ip", "last_login_time",
                        "create_id", "update_id", "update_time", "sys_rights", "sys_role", "sys_org"));
        assertThat(facade.doPageGrid(query).getItems()).hasSize(1);
        when(sysUserMapper.selectOne(any(), eq(true))).thenAnswer(call -> {
            LambdaQueryWrapper<SysUser> detail = call.getArgument(0);
            assertThat(detail.getSqlSelect()).contains("create_time")
                    .doesNotContain("create_id", "update_id", "update_time");
            return new SysUser();
        });
        assertThat(facade.doGetById(USER_ID)).isNotNull();
        verify(sysUserMapper, never()).selectList(any());
        verifyNoInteractions(sysRightsService);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"001000", "0010", "001%"})
    void rejectsInvalidManagerPathBeforeWritingAccounts(String orgCode) {
        var loginUser = LoginUserDetails.forSession("manager", "account", "Manager", "rights", "org", orgCode, "Org",
                Set.of(), "role", "001001", "Manager", Set.of());
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(loginUser, null, loginUser.getAuthorities()));

        assertThatThrownBy(() -> facade.doCreate(userCreateParam())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> facade.doDeleteById(USER_ID)).isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(sysUserMapper, sysRightsService, accountCredentialRevoker, events);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"002", "001000", "001%", "ADMINISTRATOR"})
    void rejectsInvalidRolePathBeforeWritingAccounts(String roleCode) {
        if ("".equals(roleCode)) {
            assertThatThrownBy(() -> LoginUserDetails.forSession("manager", "account", "Manager", "rights", "org", "001",
                    "Org", Set.of(), "role", roleCode, "Manager", Set.of())).isInstanceOf(IllegalArgumentException.class);
            return;
        }
        var loginUser = LoginUserDetails.forSession("manager", "account", "Manager", "rights", "org", "001", "Org",
                Set.of(), "role", roleCode, "Manager", Set.of());
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(loginUser, null, loginUser.getAuthorities()));
        assertThatThrownBy(() -> facade.doCreate(userCreateParam())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> facade.doDeleteById(USER_ID)).isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(sysUserMapper);
    }

    @Test
    void pageWithoutFiltersReturnsRowsAndTotalInRequestedOrder() {
        stubPage(condition -> {
            assertThat(condition.getSql()).contains("ORDER BY create_time DESC,sys_user_id DESC");
            assertThat(condition.getParameterMappings()).isEmpty();
        });

        var result = facade.doPageGrid(userPageQuery());

        assertThat(result.getItems()).singleElement().satisfies(row -> {
            assertThat(row.getSysUserId()).isEqualTo(USER_ID);
            assertThat(row.getSysUserName()).isEqualTo("测试用户");
            assertThat(row.getEnabled()).isFalse();
        });
        assertThat(result.getTotal()).isEqualTo(520L);
        verify(sysUserMapper, never()).selectList(any());
    }

    @Test
    void resolvesBothAuditNamesInOneQueryForTheWholePage() {
        var first = new SysUser();
        first.setSysUserId("first");
        first.setSysUserName("甲");
        first.setCreateId("first");
        first.setUpdateId("FIRST");
        var second = new SysUser();
        second.setSysUserId("second");
        second.setSysUserName("乙");
        second.setCreateId("first");
        second.setUpdateId("second");
        stubPage(sql -> assertThat(sql.getSql()).contains("create_id", "create_time", "update_id", "update_time")
                .doesNotContain("sys_user_pwd", " JOIN "), List.of(first, second));
        when(sysUserMapper.selectList(any())).thenAnswer(call -> {
            LambdaQueryWrapper<SysUser> query = call.getArgument(0);
            assertThat(query.getSqlSegment()).contains("sys_user_id IN");
            assertThat(query.getParamNameValuePairs().values()).containsExactlyInAnyOrder("first", "second");
            return List.of(second, first);
        });

        var rows = facade.doPageGrid(userPageQuery()).getItems();

        assertThat(rows).extracting("createName").containsExactly("甲", "甲");
        assertThat(rows).extracting("updateName").containsExactly("甲", "乙");
        verify(sysUserMapper).selectList(any());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" \t", "\u3000"})
    void pageOmitsBlankAccountAndNameFilters(String blank) {
        stubPage(condition -> {
            assertThat(condition.getSql()).doesNotContain("sys_user_code =", "sys_user_name LIKE");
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
                    "ORDER BY create_time DESC,sys_user_id DESC");
            var parameters = MAPPER_CONFIGURATION.newMetaObject(condition.getParameterObject());
            assertThat(condition.getParameterMappings()).extracting(p -> parameters.getValue(p.getProperty()))
                    .containsExactly(code, "%" + name + "%", false);
        });
        var query = userPageQuery();
        query.setSysUserCode(code);
        query.setSysUserName(name);
        query.setEnabled(false);

        assertThat(facade.doPageGrid(query).getTotal()).isEqualTo(520L);
    }

    @Test
    void returnsDetailForStoredUser() {
        var stored = stubStoredUser();
        stored.setSysUserName("更新人");
        stored.setCreateId("removed");
        stored.setUpdateId(USER_ID);
        when(sysUserMapper.selectList(any())).thenReturn(List.of(stored));
        when(sysUserMapper.selectOne(any(), eq(true))).thenReturn(stored);

        var detail = facade.doGetById(USER_ID);

        assertThat(detail).isNotNull();
        assertThat(detail.getSysUserId()).isEqualTo(USER_ID);
        assertThat(detail.getRemark()).isEqualTo("旧备注");
        assertThat(detail.getCreateId()).isEqualTo("removed");
        assertThat(detail.getCreateName()).isNull();
        assertThat(detail.getUpdateName()).isEqualTo("更新人");
        verify(sysUserMapper).selectList(any());
        verify(sysUserMapper).selectOne(any(), eq(true));
    }

    @Test
    void missingUserReturnsNoDetail() {
        assertThat(facade.doGetById(USER_ID)).isNull();
        verify(sysUserMapper).selectOne(any(), eq(true));
    }

    @Test
    void deletesOnlyTheUsersExtraRowsBeforeAssignmentsAndCredentials() {
        var user = new SysUser();
        user.setSysUserId(USER_ID);
        var assignment = new SysRights();
        assignment.setSysRightsId("right");
        var extra = new SysRightsExtra();
        extra.setSysRightsExtraId("extra");
        extra.setSysRightsId("right");
        extra.setSysOrgId("shared");
        extra.setSysOrgCode("001002");
        when(sysUserMapper.selectById(USER_ID)).thenReturn(user);
        when(sysUserMapper.deleteById(USER_ID)).thenReturn(1);
        when(sysRightsService.listAssignmentsBySysUserId(USER_ID)).thenReturn(List.of(assignment));
        when(sysRightsExtraService.listBySysRightsIds(List.of("right"))).thenReturn(List.of(extra));
        when(sysRightsExtraService.deleteById("extra")).thenReturn(true);
        when(sysRightsService.deleteById("right")).thenReturn(true);

        assertThat(facade.doDeleteById(USER_ID).getCode()).isZero();
        var calls = inOrder(sysRightsExtraService, sysRightsService, accountCredentialRevoker);
        calls.verify(sysRightsExtraService).deleteById("extra");
        calls.verify(sysRightsService).deleteById("right");
        calls.verify(accountCredentialRevoker).revokeAllByUserId(USER_ID);
        verify(sysRightsExtraService, never()).deleteBySysOrgId(any());
    }

    @Test
    void missingUserDoesNotDeleteAssignmentsOrRevokeCredentials() {
        assertThat(facade.doDeleteById(USER_ID).getCode()).isEqualTo(4004);
        verify(sysUserMapper, never()).deleteById(USER_ID);
        verify(sysRightsService).lockActiveAdministratorUserIds();
        verifyNoInteractions(accountCredentialRevoker);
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
            var writes = inOrder(sysUserMapper, sysRightsService, accountCredentialRevoker, events);
            writes.verify(sysUserMapper).deleteById(USER_ID);
            writes.verify(sysRightsService).listAssignmentsBySysUserId(USER_ID);
            writes.verify(accountCredentialRevoker).revokeAllByUserId(USER_ID);
            writes.verify(events).publishEvent(new SysUserDisplayChanged(USER_ID));
        } else {
            verify(sysRightsService, never()).listAssignmentsBySysUserId(any());
            verifyNoInteractions(accountCredentialRevoker, events);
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
        verifyNoInteractions(accountCredentialRevoker);
    }

    @TestConfiguration(proxyBeanMethods = false)
    @EnableTransactionManagement
    static class TransactionConfig {
    }

    private AnnotationConfigApplicationContext transactionContext(Connection connection) throws SQLException {
        var dataSource = mock(DataSource.class);
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.getTransactionIsolation()).thenReturn(Connection.TRANSACTION_REPEATABLE_READ);
        when(connection.getAutoCommit()).thenReturn(true);
        var context = new AnnotationConfigApplicationContext();
        context.register(TransactionConfig.class);
        context.registerBean(DataSourceTransactionManager.class, () -> new DataSourceTransactionManager(dataSource));
        context.registerBean(SysUserFacade.class, () -> facade);
        context.refresh();
        return context;
    }

    @Test
    void createsUserAtDefaultIsolationAndReturnsAssignedId() throws SQLException {
        var connection = mock(Connection.class);
        when(passwordEncoder.encode(TEST_PASSWORD)).thenReturn("encoded-password");
        when(sysUserMapper.insert(any(SysUser.class))).thenAnswer(invocation -> {
            SysUser sysUser = invocation.getArgument(0);
            assertThat(sysUser.getSysUserPwd()).isEqualTo("encoded-password");
            sysUser.setSysUserId(USER_ID);
            return 1;
        });

        try (var context = transactionContext(connection)) {
            var result = context.getBean(ISysUserFacade.class).doCreate(userCreateParam());

            assertThat(result.getCode()).isEqualTo(ResultCode.SUCCESS.getCode());
            assertThat(result.getData()).isEqualTo(USER_ID);
        }
        var writes = inOrder(connection, sysUserMapper);
        verify(connection, never()).setTransactionIsolation(anyInt());
        writes.verify(sysUserMapper).exists(any());
        writes.verify(sysUserMapper).insert(any(SysUser.class));
        writes.verify(connection).commit();
        verify(sysUserMapper, never()).selectById(any());
    }

    @Test
    void concurrentAccountInsertReportsTheSameDuplicateAndRollsBack() throws SQLException {
        var connection = mock(Connection.class);
        var cause = new SQLException("Duplicate entry 'alice-0' for key 'sys_user.uk_sys_user_code_deleted'", "23000", 1062);
        when(sysUserMapper.insert(any(SysUser.class))).thenThrow(new DuplicateKeyException("insert", cause));

        try (var context = transactionContext(connection)) {
            var users = context.getBean(ISysUserFacade.class);
            assertThatThrownBy(() -> users.doCreate(userCreateParam()))
                    .isInstanceOfSatisfying(BusinessException.class, error -> assertThat(error.getCode()).isEqualTo(4102))
                    .hasMessage("用户代码已存在");
        }
        verify(connection).rollback();
        verify(connection, never()).commit();
    }

    @ParameterizedTest
    @ValueSource(strings = {"PRIMARY", "sys_user.uk_unknown", "uk_sys_role_code_deleted", "uk_sys_user_code_deleted_extra"})
    void propagatesUnrelatedDuplicateKeys(String key) {
        var cause = new SQLException("Duplicate entry 'uk_sys_user_code_deleted' for key '" + key + "'", "23000", 1062);
        var failure = new DuplicateKeyException("insert", cause);
        when(sysUserMapper.insert(any(SysUser.class))).thenThrow(failure);
        assertThatThrownBy(() -> facade.doCreate(userCreateParam())).isSameAs(failure);
    }

    @Test
    void duplicateAccountIsRejectedEvenWhenDisabled() {
        when(sysUserMapper.exists(any())).thenAnswer(invocation -> {
            LambdaQueryWrapper<SysUser> condition = invocation.getArgument(0);
            String sql = MAPPER_CONFIGURATION.getMappedStatement(SysUserMapper.class.getName() + ".selectCount")
                    .getBoundSql(Map.of(Constants.WRAPPER, condition)).getSql();
            assertThat(sql.strip()).contains("sys_user_code =", "deleted=0").doesNotContain("enabled").endsWith(")");
            assertThat(condition.getParamNameValuePairs().values()).containsExactly("alice");
            return true;
        });

        var result = facade.doCreate(userCreateParam());

        assertThat(result.getCode()).isEqualTo(ResultCode.DUPLICATE_RECORD.getCode());
        assertThat(result.getMessage()).isEqualTo("用户代码已存在");
        verify(sysUserMapper).exists(any());
        verify(sysUserMapper, never()).insert(any(SysUser.class));
    }

    @Test
    void insertingNoRowsReturnsDataWriteFailed() {
        when(passwordEncoder.encode(TEST_PASSWORD)).thenReturn("encoded-password");
        when(sysUserMapper.exists(any())).thenReturn(false);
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
        verifyNoInteractions(events);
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
        verify(accountCredentialRevoker).revokeAllByUserId(USER_ID);
    }

    @Test
    void rollsBackAccountChangeWhenCredentialRevocationFails() throws SQLException {
        stubStoredUser();
        var connection = mock(Connection.class);
        when(sysUserMapper.update(isNull(), any())).thenReturn(1);
        var failure = new ServiceUnavailableException("credential store unavailable");
        doThrow(failure).when(accountCredentialRevoker).revokeAllByUserId(USER_ID);

        try (var context = transactionContext(connection)) {
            var users = context.getBean(ISysUserFacade.class);
            assertThatThrownBy(() -> users.doEnabledById(disableParam())).isSameAs(failure);
        }
        var writes = inOrder(sysUserMapper, accountCredentialRevoker, connection);
        writes.verify(sysUserMapper).update(isNull(), any());
        writes.verify(accountCredentialRevoker).revokeAllByUserId(USER_ID);
        writes.verify(connection).rollback();
        verify(connection, never()).commit();
    }

    @Test
    void changingEnabledWithNoRowsReturnsVersionConflict() {
        stubStoredUser();
        when(sysUserMapper.update(isNull(), any())).thenReturn(0);

        var result = facade.doEnabledById(disableParam());

        assertThat(result.getCode()).isEqualTo(ResultCode.VERSION_CONFLICT.getCode());
        assertThat(result.getMessage()).isEqualTo("用户状态已变化，请刷新后重试");
        verify(sysUserMapper).selectById(USER_ID);
        verifyNoInteractions(accountCredentialRevoker);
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
        verify(accountCredentialRevoker).revokeAllByUserId(USER_ID);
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
        verifyNoInteractions(accountCredentialRevoker);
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
        verify(events).publishEvent(new SysUserDisplayChanged(USER_ID));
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
    void clearsOnlyLiveAccountsStillUsingTheDeletedAvatar() {
        when(sysUserMapper.<String>selectObjs(any())).thenAnswer(call -> {
            LambdaQueryWrapper<SysUser> query = call.getArgument(0);
            var sql = MAPPER_CONFIGURATION.getMappedStatement(SysUserMapper.class.getName() + ".selectObjs")
                    .getBoundSql(Map.of(Constants.WRAPPER, query)).getSql();
            assertThat(sql).contains("sys_user_id", "avatar_file_id = ?").containsPattern("deleted\\s*=\\s*0");
            assertThat(query.getParamNameValuePairs().values()).containsExactly("old-file");
            return List.of("first", "second");
        });
        when(sysUserMapper.update(isNull(), any())).thenAnswer(call -> {
            LambdaUpdateWrapper<SysUser> fields = call.getArgument(1);
            var params = Map.of(Constants.WRAPPER, fields);
            var update = MAPPER_CONFIGURATION.getMappedStatement(SysUserMapper.class.getName() + ".update");
            var bound = update.getBoundSql(params);
            assertThat(bound.getSql()).contains("avatar_file_id=?", "update_id=?", "update_time=?", "sys_user_id IN")
                    .containsPattern("version\\s*=\\s*version\\s*\\+\\s*1")
                    .containsPattern("deleted\\s*=\\s*0").contains("avatar_file_id = ?");
            var meta = MAPPER_CONFIGURATION.newMetaObject(params);
            var values = bound.getParameterMappings().stream().map(p -> meta.getValue(p.getProperty())).toList();
            assertThat(values).startsWith(null, "admin").endsWith("first", "second", "old-file");
            // 另一账号在查询后已经更换头像，实际只命中一行。
            return 1;
        });

        service.clearAvatarByFileId("old-file");

        verify(sysUserMapper).update(isNull(), any());
    }

    @Test
    void deletingAnUnusedAvatarDoesNotWriteAccounts() {
        service.clearAvatarByFileId("unused");
        verify(sysUserMapper, never()).update(isNull(), any());
    }

    @Test
    void writesSuppliedFailureStateAndAdvancesTheVersion() {
        var user = stubStoredUser();
        var start = LocalDateTime.of(2026, 12, 11, 10, 30);
        var lockedUntil = start.plusMinutes(20);
        when(sysUserMapper.update(isNull(), any())).thenAnswer(invocation -> {
            LambdaUpdateWrapper<SysUser> fields = invocation.getArgument(1);
            var params = Map.of(Constants.WRAPPER, fields);
            var meta = MAPPER_CONFIGURATION.newMetaObject(params);
            var update = MAPPER_CONFIGURATION.getMappedStatement(SysUserMapper.class.getName() + ".update");
            var values = update.getBoundSql(params).getParameterMappings().stream()
                    .map(binding -> meta.getValue(binding.getProperty())).toList();
            assertThat(fields.getSqlSet()).startsWith("login_fail_count=")
                    .containsSubsequence("login_fail_start=", "login_locked_until=");
            assertThat(values).startsWith(3, start, lockedUntil).endsWith(USER_ID, 4L);
            return 1;
        });

        assertThat(service.updateLoginFailuresById(user, 3, start, lockedUntil)).isTrue();
        assertThat(user.getVersion()).isEqualTo(5L);
    }

    @Test
    void missedPasswordFailureWritesKeepTheOriginalVersion() {
        var user = stubStoredUser();
        when(sysUserMapper.update(isNull(), any())).thenReturn(0);

        assertThat(service.updateLoginFailuresById(user, 1, LocalDateTime.of(2026, 12, 11, 10, 30), null)).isFalse();
        assertThat(service.clearPasswordFailures(user)).isFalse();
        assertThat(user.getVersion()).isEqualTo(4L);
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

        assertThat(service.clearPasswordFailures(sysUser)).isTrue();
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
        stubPage(conditionAssertions, List.of(sysUser));
    }

    private void stubPage(Consumer<BoundSql> conditionAssertions, List<SysUser> records) {
        when(sysUserMapper.selectPage(any(Page.class), any())).thenAnswer(invocation -> {
            Page<SysUser> page = invocation.getArgument(0);
            assertThat(page.getCurrent()).isEqualTo(2L);
            assertThat(page.getSize()).isEqualTo(501L);
            var parameters = Map.of(Constants.WRAPPER, (Object) invocation.getArgument(1));
            conditionAssertions.accept(MAPPER_CONFIGURATION.getMappedStatement(SysUserMapper.class.getName()
                    + ".selectList").getBoundSql(parameters));
            page.setRecords(records);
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
