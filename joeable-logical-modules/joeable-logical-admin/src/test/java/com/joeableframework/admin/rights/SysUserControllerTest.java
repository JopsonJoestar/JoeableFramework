package com.joeableframework.admin.rights;

import com.joeableframework.admin.modules.rights.controller.SysUserController;
import com.joeableframework.admin.modules.rights.convert.AdminNameContext;
import com.joeableframework.admin.modules.rights.convert.SysUserConvert;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysUserDisplay;
import com.joeableframework.admin.modules.rights.domain.entity.SysUser;
import com.joeableframework.admin.modules.rights.facade.ISysUserAvatarFacade;
import com.joeableframework.admin.modules.rights.facade.ISysUserFacade;
import com.joeableframework.admin.modules.rights.handler.RightsExceptionHandler;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.handler.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mapstruct.factory.Mappers;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class SysUserControllerTest {

    private static final String USER_PATH = "/rights/sys-user";
    private static final String USER_ID = "test-user";
    private static final String TEST_PASSWORD = "user-test-password";
    private static final Map<String, Map<String, ?>> WRITE_REQUESTS_BY_ID = Map.of(
            "/update-by-id", Map.of("sysUserName", "更新名称"),
            "/enabled", Map.of("enabled", false),
            "/reset-pwd", Map.of("sysUserPwd", TEST_PASSWORD));

    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final ISysUserAvatarFacade avatars = mock(ISysUserAvatarFacade.class);
    private ISysUserFacade sysUserFacade;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        sysUserFacade = mock(ISysUserFacade.class);
        mvc = standaloneSetup(new SysUserController(sysUserFacade, avatars))
                .setControllerAdvice(new GlobalExceptionHandler(), new RightsExceptionHandler())
                .build();
    }

    @Test
    void requiresUserIdForCurrentAvatar() throws Exception {
        mvc.perform(get(USER_PATH + "/avatar").param("sysFileId", "other")).andExpect(jsonPath("$.code").value(not(0)));
        verifyNoInteractions(avatars);
        mvc.perform(get(USER_PATH + "/avatar").param("sysUserId", USER_ID)).andExpect(status().isOk());
        verify(avatars).doGetAvatar(eq(USER_ID), eq(false), any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "?page=1", "?pageSize=20"})
    void rejectsMissingPagination(String queryString) throws Exception {
        mvc.perform(get(USER_PATH + "/page" + queryString))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(4000));
        verifyNoInteractions(sysUserFacade);
    }

    @Test
    void acceptsPageSizeAboveFiveHundred() throws Exception {
        mvc.perform(get(USER_PATH + "/page").param("page", "1").param("pageSize", "501"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
        verify(sysUserFacade).doPageGrid(argThat(query -> query.getPage() == 1 && query.getPageSize() == 501));
    }

    @ParameterizedTest
    @CsvSource({"0, 20", "1, 0", "1.5, 20", "1, 20.5"})
    void rejectsInvalidPagination(String page, String pageSize) throws Exception {
        mvc.perform(get(USER_PATH + "/page").param("page", page).param("pageSize", pageSize))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(4000));
        verifyNoInteractions(sysUserFacade);
    }

    @Test
    void validatesAndUsesTheStrippedAccountCode() throws Exception {
        String accountCode = "Ab".repeat(25);
        when(sysUserFacade.doCreate(any())).thenReturn(R.ok(USER_ID));
        mvc.perform(jsonPost("/create", Map.of("sysUserCode", "  " + accountCode + "  ",
                        "sysUserName", "测试用户", "sysUserPwd", TEST_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data").value(USER_ID));
        verify(sysUserFacade).doCreate(argThat(param -> accountCode.equals(param.getSysUserCode())));
    }

    @Test
    void rejectsBlankAndOverlongAccountCodes() throws Exception {
        mvc.perform(jsonPost("/create", Map.of("sysUserCode", "   ",
                        "sysUserName", "测试用户", "sysUserPwd", TEST_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(4000));
        mvc.perform(jsonPost("/create", Map.of("sysUserCode", "  " + "a".repeat(51) + "  ",
                        "sysUserName", "测试用户", "sysUserPwd", TEST_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(4000));
        verifyNoInteractions(sysUserFacade);
    }

    @ParameterizedTest
    @ValueSource(strings = {"invalid", "   "})
    void rejectsInvalidEmailOnCreateAndUpdate(String email) throws Exception {
        mvc.perform(jsonPost("/create", Map.of("sysUserCode", "test-user", "sysUserName", "测试用户",
                        "sysUserPwd", TEST_PASSWORD, "sysUserEmail", email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(4000));
        mvc.perform(jsonPost("/update-by-id", Map.of("sysUserId", "test-user", "sysUserName", "测试用户",
                        "sysUserEmail", email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(4000));
        verifyNoInteractions(sysUserFacade);
    }

    @Test
    void acceptsEmptyEmailAndReturnsUserIdOnCreateAndUpdate() throws Exception {
        when(sysUserFacade.doCreate(any())).thenReturn(R.ok(USER_ID));
        when(sysUserFacade.doUpdateById(any())).thenReturn(R.ok(USER_ID));
        mvc.perform(jsonPost("/create", Map.of("sysUserCode", "test-user", "sysUserName", "测试用户",
                        "sysUserPwd", TEST_PASSWORD, "sysUserEmail", "")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data").value(USER_ID));
        mvc.perform(jsonPost("/update-by-id", Map.of("sysUserId", USER_ID, "sysUserName", "测试用户",
                        "sysUserEmail", "")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data").value(USER_ID));
    }

    @Test
    void returnsDuplicateAccountFailureFromFacade() throws Exception {
        when(sysUserFacade.doCreate(any()))
                .thenReturn(R.fail(ResultCode.DUPLICATE_RECORD, "用户代码已存在"));

        mvc.perform(jsonPost("/create", Map.of("sysUserCode", "test-user", "sysUserName", "测试用户",
                        "sysUserPwd", TEST_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(4102))
                .andExpect(jsonPath("$.message").value("用户代码已存在"));
    }

    @Test
    void createReturnsLockContentionWithoutRetrying() throws Exception {
        when(sysUserFacade.doCreate(any())).thenThrow(new CannotAcquireLockException("internal lock detail"));

        mvc.perform(jsonPost("/create", Map.of("sysUserCode", "test-user", "sysUserName", "测试用户",
                        "sysUserPwd", TEST_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(4109))
                .andExpect(content().string(not(containsString("internal lock detail"))));
        verify(sysUserFacade).doCreate(any());
    }

    @Test
    void returnsUserDetailForGetById() throws Exception {
        var user = new SysUser();
        user.setSysUserId(USER_ID);
        user.setSysUserName("测试用户");
        user.setCreateId("creator");
        user.setCreateTime(LocalDateTime.of(2026, 1, 2, 3, 4, 5));
        user.setUpdateId("removed-user");
        user.setUpdateTime(user.getCreateTime().plusHours(1));
        var names = AdminNameContext.forUsers(List.of(new SysUserDisplay("creator", "alice", "创建人")));
        var detail = Mappers.getMapper(SysUserConvert.class).toDetail(user, names);
        when(sysUserFacade.doGetById(USER_ID)).thenReturn(detail);

        mvc.perform(get(USER_PATH + "/get-by-id").param("sysUserId", USER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.sysUserId").value(USER_ID))
                .andExpect(jsonPath("$.data.sysUserName").value("测试用户"))
                .andExpect(jsonPath("$.data.createId").value("creator"))
                .andExpect(jsonPath("$.data.createName").value("创建人"))
                .andExpect(jsonPath("$.data.createTime").isString())
                .andExpect(jsonPath("$.data.updateId").value("removed-user"))
                .andExpect(jsonPath("$.data.updateName").value(nullValue()))
                .andExpect(jsonPath("$.data.updateTime").isString())
                .andExpect(jsonPath("$.data.audit").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.data.version").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.data.deleted").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.data.sysUserPwd").doesNotHaveJsonPath());
    }

    @Test
    void disablingReturnsFalseAsSuccessfulData() throws Exception {
        when(sysUserFacade.doEnabledById(argThat(param -> USER_ID.equals(param.getSysUserId())
                && Boolean.FALSE.equals(param.getEnabled())))).thenReturn(R.ok(false));

        mvc.perform(jsonPost("/enabled", Map.of("sysUserId", USER_ID, "enabled", false)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data").value(false));
    }

    @Test
    void rejectsMissingEnabledState() throws Exception {
        mvc.perform(jsonPost("/enabled", Map.of("sysUserId", USER_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(4000));
        verifyNoInteractions(sysUserFacade);
    }

    @Test
    void reportsAllInvalidFieldsOnceAndKeepsRawValuesPrivate() throws Exception {
        mvc.perform(jsonPost("/create", Map.of("sysUserCode", "   ", "sysUserName", "名".repeat(101),
                        "sysUserPwd", "secret", "sysUserEmail", "invalid-email")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4000))
                .andExpect(jsonPath("$.message").value("请求参数无效"))
                .andExpect(jsonPath("$.data.errors.length()").value(4))
                .andExpect(jsonPath("$.data.errors[0].field").value("sysUserCode"))
                .andExpect(jsonPath("$.data.errors[0].message").value("用户代码不能为空"))
                .andExpect(jsonPath("$.data.errors[1].field").value("sysUserEmail"))
                .andExpect(jsonPath("$.data.errors[2].field").value("sysUserName"))
                .andExpect(jsonPath("$.data.errors[3].field").value("sysUserPwd"))
                .andExpect(jsonPath("$.data.errors[3].message").value("密码至少需要8个字符"))
                .andExpect(content().string(not(containsString("secret"))))
                .andExpect(content().string(not(containsString("invalid-email"))));
        verifyNoInteractions(sysUserFacade);
    }

    @Test
    void rejectsInvalidPasswordsBeforeCreationOrReset() throws Exception {
        for (String password : List.of("       ", "        ", "1234567", "😀".repeat(7), "a".repeat(73),
                "密".repeat(24) + "a", "😀".repeat(19))) {
            for (var request : List.of(
                    jsonPost("/create", Map.of("sysUserCode", "test", "sysUserName", "测试", "sysUserPwd", password)),
                    jsonPost("/reset-pwd", Map.of("sysUserId", USER_ID, "sysUserPwd", password)))) {
                mvc.perform(request).andExpect(status().isOk())
                        .andExpect(jsonPath("$.code").value(4000))
                        .andExpect(jsonPath("$.data.errors.length()").value(1))
                        .andExpect(jsonPath("$.data.errors[0].field").value("sysUserPwd"))
                        .andExpect(content().string(not(containsString(password))));
            }
        }
        mvc.perform(jsonPost("/reset-pwd", Map.of("sysUserId", USER_ID, "sysUserPwd", " ")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4000))
                .andExpect(jsonPath("$.data.errors.length()").value(1))
                .andExpect(jsonPath("$.data.errors[0].message").value("密码不能为空"));
        mvc.perform(jsonPost("/reset-pwd", Map.of("sysUserId", USER_ID)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4000))
                .andExpect(jsonPath("$.data.errors[0].message").value("密码不能为空"));
        verifyNoInteractions(sysUserFacade);
    }

    @ParameterizedTest
    @ValueSource(strings = {"12345678", "joeable@123", "汉字密码测试中文", " 123456 "})
    void acceptsEightCharactersWithoutComplexityOrTrimming(String password) throws Exception {
        when(sysUserFacade.doCreate(any())).thenReturn(R.ok(USER_ID));
        when(sysUserFacade.doResetPwd(any())).thenReturn(R.ok());

        mvc.perform(jsonPost("/create", Map.of("sysUserCode", "test", "sysUserName", "测试", "sysUserPwd", password)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
        mvc.perform(jsonPost("/reset-pwd", Map.of("sysUserId", USER_ID, "sysUserPwd", password)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
        verify(sysUserFacade).doCreate(argThat(param -> password.equals(param.getSysUserPwd())));
        verify(sysUserFacade).doResetPwd(argThat(param -> password.equals(param.getSysUserPwd())));
    }

    @Test
    void acceptsEightSupplementaryCharactersAndExactlySeventyTwoBytes() throws Exception {
        when(sysUserFacade.doResetPwd(any())).thenReturn(R.ok());
        for (String password : List.of("😀".repeat(8), "😀".repeat(18), "密".repeat(24), "a".repeat(72))) {
            mvc.perform(jsonPost("/reset-pwd", Map.of("sysUserId", USER_ID, "sysUserPwd", password)))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
            verify(sysUserFacade).doResetPwd(argThat(param -> password.equals(param.getSysUserPwd())));
        }
    }

    @Test
    void enforcesIdLengthOnRequestParametersAndBodies() throws Exception {
        String id = "x".repeat(32);
        when(sysUserFacade.doEnabledById(any())).thenReturn(R.ok(false));
        mvc.perform(get(USER_PATH + "/get-by-id").param("sysUserId", id))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4004));
        mvc.perform(jsonPost("/enabled", Map.of("sysUserId", id, "enabled", false)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
        for (var request : List.of(get(USER_PATH + "/get-by-id").param("sysUserId", id + "x"),
                jsonPost("/enabled", Map.of("sysUserId", id + "x", "enabled", false)))) {
            mvc.perform(request).andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(4000))
                    .andExpect(jsonPath("$.data.errors[0].field").value("sysUserId"))
                    .andExpect(jsonPath("$.data.errors[0].message").value("ID 最多 32 个字符"));
        }
    }

    @Test
    void resetPasswordReturnsEmptySuccess() throws Exception {
        when(sysUserFacade.doResetPwd(any())).thenReturn(R.ok());

        mvc.perform(jsonPost("/reset-pwd", Map.of("sysUserId", USER_ID, "sysUserPwd", TEST_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test
    void lockContentionDoesNotExposeDatabaseDetailsOrReportAVersionConflict() throws Exception {
        when(sysUserFacade.doDeleteById(USER_ID)).thenThrow(new CannotAcquireLockException("internal lock detail"));

        mvc.perform(post(USER_PATH + "/delete-by-id").param("sysUserId", USER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(4109))
                .andExpect(content().string(not(containsString("internal lock detail"))));
    }

    @Test
    void deleteReturnsEmptySuccess() throws Exception {
        when(sysUserFacade.doDeleteById(USER_ID)).thenReturn(R.ok());

        mvc.perform(post(USER_PATH + "/delete-by-id").param("sysUserId", USER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data").doesNotExist());
        verify(sysUserFacade).doDeleteById(USER_ID);
    }

    @Test
    void rejectsMissingOrBlankUserId() throws Exception {
        mvc.perform(get(USER_PATH + "/get-by-id"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(4101));
        mvc.perform(get(USER_PATH + "/get-by-id").param("sysUserId", " "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(4000));
        mvc.perform(post(USER_PATH + "/delete-by-id"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(4101));
        mvc.perform(post(USER_PATH + "/delete-by-id").param("sysUserId", " "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(4000));
        for (var request : WRITE_REQUESTS_BY_ID.entrySet()) {
            var body = new HashMap<String, Object>(request.getValue());
            mvc.perform(jsonPost(request.getKey(), body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(4000));
            body.put("sysUserId", " ");
            mvc.perform(jsonPost(request.getKey(), body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(4000));
        }
        verifyNoInteractions(sysUserFacade);
    }

    @Test
    void passesUserIdUnchangedAndReturnsResourceNotFound() throws Exception {
        String userId = " missing-user ";
        when(sysUserFacade.doGetById(userId)).thenReturn(null);
        when(sysUserFacade.doUpdateById(argThat(param -> userId.equals(param.getSysUserId()))))
                .thenReturn(R.fail(ResultCode.RESOURCE_NOT_FOUND));
        when(sysUserFacade.doEnabledById(argThat(param -> userId.equals(param.getSysUserId())
                && Boolean.FALSE.equals(param.getEnabled()))))
                .thenReturn(R.fail(ResultCode.RESOURCE_NOT_FOUND));
        when(sysUserFacade.doResetPwd(argThat(param -> userId.equals(param.getSysUserId()))))
                .thenReturn(R.fail(ResultCode.RESOURCE_NOT_FOUND));
        when(sysUserFacade.doDeleteById(userId)).thenReturn(R.fail(ResultCode.RESOURCE_NOT_FOUND));

        mvc.perform(get(USER_PATH + "/get-by-id").param("sysUserId", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(4004))
                .andExpect(jsonPath("$.message").value(ResultCode.RESOURCE_NOT_FOUND.getMessage()));
        verify(sysUserFacade).doGetById(userId);
        mvc.perform(post(USER_PATH + "/delete-by-id").param("sysUserId", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(4004));
        verify(sysUserFacade).doDeleteById(userId);
        for (var request : WRITE_REQUESTS_BY_ID.entrySet()) {
            var body = new HashMap<String, Object>(request.getValue());
            body.put("sysUserId", userId);
            mvc.perform(jsonPost(request.getKey(), body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(4004));
        }
    }

    private MockHttpServletRequestBuilder jsonPost(String action, Map<String, ?> body) {
        return post(USER_PATH + action)
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(body));
    }
}
