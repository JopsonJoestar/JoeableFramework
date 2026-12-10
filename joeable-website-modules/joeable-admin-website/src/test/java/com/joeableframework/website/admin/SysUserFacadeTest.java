package com.joeableframework.website.admin;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.business.admin.modules.rights.convert.SysUserConvert;
import com.joeableframework.business.admin.modules.rights.domain.dto.param.SysUserChangeEnabledParam;
import com.joeableframework.business.admin.modules.rights.domain.dto.param.SysUserCreateParam;
import com.joeableframework.business.admin.modules.rights.domain.dto.param.SysUserPageQuery;
import com.joeableframework.business.admin.modules.rights.domain.dto.param.SysUserResetPwdParam;
import com.joeableframework.business.admin.modules.rights.domain.dto.param.SysUserUpdateParam;
import com.joeableframework.business.admin.modules.rights.domain.entity.SysUser;
import com.joeableframework.business.admin.modules.rights.facade.impl.SysUserFacade;
import com.joeableframework.business.admin.modules.rights.mapper.SysUserMapper;
import com.joeableframework.business.admin.modules.rights.service.impl.SysUserService;
import com.joeableframework.business.admin.modules.rights.support.SysUserAccountLock;
import com.joeableframework.core.domain.result.ResultCode;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mapstruct.factory.Mappers;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SysUserFacadeTest {

    private static final String USER_ID = "user-id";
    private static final String TEST_PASSWORD = "test-password-123";

    private final SysUserMapper mapper = mock(SysUserMapper.class);
    private final SysUserService service = new SysUserService();
    private final SysUserAccountLock accountLock = mock(SysUserAccountLock.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final SysUserFacade facade = new SysUserFacade(service, Mappers.getMapper(SysUserConvert.class),
            accountLock, passwordEncoder);

    @BeforeAll
    static void initializeMapperMetadata() {
        new MybatisConfiguration().addMapper(SysUserMapper.class);
    }

    @BeforeEach
    void setMapper() {
        ReflectionTestUtils.setField(service, "baseMapper", mapper);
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
    void deleteReturnsResultAfterAcquiringAccountLock(int deletedRows, int expectedCode) {
        when(mapper.deleteById(USER_ID)).thenReturn(deletedRows);

        var result = facade.doDeleteById(USER_ID);

        assertThat(result.getCode()).isEqualTo(expectedCode);
        assertThat(result.getData()).isNull();
        var writes = inOrder(accountLock, mapper);
        writes.verify(accountLock).acquire();
        writes.verify(mapper).deleteById(USER_ID);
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
    void createRejectsInvalidPasswordBeforeLockingOrWriting() {
        var param = userCreateParam();
        param.setSysUserPwd("short-pwd");

        var result = facade.doCreate(param);

        assertThat(result.getCode()).isEqualTo(ResultCode.INVALID_ARGUMENT.getCode());
        assertThat(result.getMessage()).isEqualTo("密码至少 15 个字符且 UTF-8 编码最多 72 字节");
        verifyNoInteractions(accountLock, mapper, passwordEncoder);
    }

    @Test
    void createReturnsConflictForDuplicateAccountWithoutInserting() {
        when(mapper.selectOne(any(), eq(true))).thenReturn(new SysUser());

        var result = facade.doCreate(userCreateParam());

        assertThat(result.getCode()).isEqualTo(ResultCode.RESOURCE_CONFLICT.getCode());
        assertThat(result.getMessage()).isEqualTo("登录账号已存在");
        var writes = inOrder(accountLock, mapper);
        writes.verify(accountLock).acquire();
        writes.verify(mapper).selectOne(any(), eq(true));
        verify(mapper, never()).insert(any(SysUser.class));
    }

    @Test
    void insertingNoRowsReturnsInternalError() {
        when(passwordEncoder.encode(TEST_PASSWORD)).thenReturn("encoded-password");
        when(mapper.selectOne(any(), eq(true))).thenAnswer(invocation -> {
            LambdaQueryWrapper<SysUser> condition = invocation.getArgument(0);
            assertThat(condition.getSqlSelect()).isEqualTo("sys_user_id");
            assertThat(condition.getSqlSegment()).contains("sys_user_code =").endsWith("LIMIT 1 FOR UPDATE");
            assertThat(condition.getParamNameValuePairs().values()).containsExactly("alice");
            return null;
        });
        when(mapper.insert(any(SysUser.class))).thenReturn(0);

        var result = facade.doCreate(userCreateParam());

        assertThat(result.getCode()).isEqualTo(ResultCode.INTERNAL_ERROR.getCode());
        var writes = inOrder(accountLock, mapper);
        writes.verify(accountLock).acquire();
        writes.verify(mapper).selectOne(any(), eq(true));
        writes.verify(mapper).insert(any(SysUser.class));
    }

    @Test
    void updateReturnsNotFoundWithoutWritingForMissingUser() {
        var result = facade.doUpdateById(profileUpdate());

        assertThat(result.getCode()).isEqualTo(ResultCode.RESOURCE_NOT_FOUND.getCode());
        verify(mapper).selectById(USER_ID);
        verify(mapper, never()).update(any(SysUser.class), any());
    }

    @Test
    void updatingNoRowsReturnsConflict() {
        stubStoredUser();
        when(mapper.update(any(SysUser.class), any())).thenReturn(0);

        var result = facade.doUpdateById(profileUpdate());

        assertThat(result.getCode()).isEqualTo(ResultCode.RESOURCE_CONFLICT.getCode());
        assertThat(result.getMessage()).isEqualTo("用户状态已变化，请刷新后重试");
        verify(mapper).selectById(USER_ID);
    }

    @Test
    void enabledChangeAndPasswordResetReturnNotFoundForMissingUser() {
        var enabledResult = facade.doEnabledById(disableParam());
        var resetResult = facade.doResetPwd(resetPwdParam());

        assertThat(enabledResult.getCode()).isEqualTo(ResultCode.RESOURCE_NOT_FOUND.getCode());
        assertThat(resetResult.getCode()).isEqualTo(ResultCode.RESOURCE_NOT_FOUND.getCode());
        verify(mapper, never()).updateById(any(SysUser.class));
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void versionedWritesReturnConflictForMissingVersion() {
        var user = new SysUser();
        user.setSysUserId(USER_ID);
        when(mapper.selectById(USER_ID)).thenReturn(user);

        var updateResult = facade.doUpdateById(profileUpdate());
        var enabledResult = facade.doEnabledById(disableParam());
        var resetResult = facade.doResetPwd(resetPwdParam());

        assertThat(updateResult.getCode()).isEqualTo(ResultCode.RESOURCE_CONFLICT.getCode());
        assertThat(enabledResult.getCode()).isEqualTo(ResultCode.RESOURCE_CONFLICT.getCode());
        assertThat(resetResult.getCode()).isEqualTo(ResultCode.RESOURCE_CONFLICT.getCode());
        assertThat(updateResult.getMessage()).isEqualTo("记录版本无效，请检查数据");
        assertThat(enabledResult.getMessage()).isEqualTo("记录版本无效，请检查数据");
        assertThat(resetResult.getMessage()).isEqualTo("记录版本无效，请检查数据");
        verify(mapper, never()).update(any(SysUser.class), any());
        verify(mapper, never()).updateById(any(SysUser.class));
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void disablingReturnsFalseWithoutLoadingDetails() {
        stubStoredUser();
        when(mapper.updateById(any(SysUser.class))).thenAnswer(invocation -> {
            SysUser update = invocation.getArgument(0);
            assertThat(update.getSysUserId()).isEqualTo(USER_ID);
            assertThat(update.getVersion()).isEqualTo(4L);
            assertThat(update.getEnabled()).isFalse();
            return 1;
        });

        var result = facade.doEnabledById(disableParam());

        assertThat(result.getCode()).isEqualTo(ResultCode.SUCCESS.getCode());
        assertThat(result.getData()).isFalse();
        verify(mapper).selectById(USER_ID);
    }

    @Test
    void changingEnabledWithNoRowsReturnsConflict() {
        stubStoredUser();
        when(mapper.updateById(any(SysUser.class))).thenReturn(0);

        var result = facade.doEnabledById(disableParam());

        assertThat(result.getCode()).isEqualTo(ResultCode.RESOURCE_CONFLICT.getCode());
        assertThat(result.getMessage()).isEqualTo("用户状态已变化，请刷新后重试");
        verify(mapper).selectById(USER_ID);
        verify(mapper).updateById(any(SysUser.class));
    }

    @Test
    void resetRejectsInvalidPasswordBeforeEncodingOrWriting() {
        stubStoredUser();
        var param = resetPwdParam();
        param.setSysUserPwd("short-pwd");

        var result = facade.doResetPwd(param);

        assertThat(result.getCode()).isEqualTo(ResultCode.INVALID_ARGUMENT.getCode());
        assertThat(result.getMessage()).isEqualTo("密码至少 15 个字符且 UTF-8 编码最多 72 字节");
        verify(mapper, never()).updateById(any(SysUser.class));
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void resetWritesPasswordHashAndReturnsEmptySuccessWithoutLoadingDetails() {
        stubStoredUser();
        when(passwordEncoder.encode(TEST_PASSWORD)).thenReturn("encoded-password");
        when(mapper.updateById(any(SysUser.class))).thenAnswer(invocation -> {
            SysUser update = invocation.getArgument(0);
            assertThat(update.getSysUserId()).isEqualTo(USER_ID);
            assertThat(update.getVersion()).isEqualTo(4L);
            assertThat(update.getSysUserPwd()).isEqualTo("encoded-password");
            return 1;
        });

        var result = facade.doResetPwd(resetPwdParam());

        assertThat(result.getCode()).isEqualTo(ResultCode.SUCCESS.getCode());
        assertThat(result.getData()).isNull();
        verify(mapper).selectById(USER_ID);
    }

    @Test
    void resettingPwdWithNoRowsReturnsConflict() {
        stubStoredUser();
        when(mapper.updateById(any(SysUser.class))).thenReturn(0);
        when(passwordEncoder.encode(TEST_PASSWORD)).thenReturn("encoded-password");

        var result = facade.doResetPwd(resetPwdParam());

        assertThat(result.getCode()).isEqualTo(ResultCode.RESOURCE_CONFLICT.getCode());
        assertThat(result.getMessage()).isEqualTo("用户状态已变化，请刷新后重试");
        verify(mapper).selectById(USER_ID);
        verify(mapper).updateById(any(SysUser.class));
    }

    @Test
    void profileUpdateUsesServerVersionAndReturnsUserIdWithoutLoadingDetails() {
        stubStoredUser();
        when(mapper.update(any(SysUser.class), any())).thenAnswer(invocation -> {
            SysUser update = invocation.getArgument(0);
            LambdaUpdateWrapper<?> wrapper = invocation.getArgument(1);
            assertThat(update.getSysUserId()).isEqualTo(USER_ID);
            assertThat(update.getVersion()).isEqualTo(4L);
            assertThat(update.getSysUserName()).isNull();
            assertThat(wrapper.getSqlSet()).contains("sys_user_name=", "sys_user_mobile=", "sys_user_email=", "remark=");
            assertThat(wrapper.getParamNameValuePairs().values()).contains("新名称", " \t ", "", null);
            return 1;
        });

        var result = facade.doUpdateById(profileUpdate());

        assertThat(result.getCode()).isEqualTo(ResultCode.SUCCESS.getCode());
        assertThat(result.getData()).isEqualTo(USER_ID);
        verify(mapper).selectById(USER_ID);
    }

    private void stubStoredUser() {
        var user = new SysUser();
        user.setSysUserId(USER_ID);
        user.setVersion(4L);
        user.setRemark("旧备注");
        when(mapper.selectById(USER_ID)).thenReturn(user);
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

    private static SysUserChangeEnabledParam disableParam() {
        var param = new SysUserChangeEnabledParam();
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
