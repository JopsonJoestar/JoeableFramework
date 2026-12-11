package com.joeableframework.website.ecwms;

import com.joeableframework.admin.modules.rights.controller.SysUserController;
import com.joeableframework.admin.modules.rights.convert.SysUserConvert;
import com.joeableframework.admin.modules.rights.domain.entity.SysUser;
import com.joeableframework.admin.modules.rights.facade.ISysUserFacade;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.handler.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mapstruct.factory.Mappers;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.json.JsonMapper;

import java.util.HashMap;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
    private ISysUserFacade sysUserFacade;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        sysUserFacade = mock(ISysUserFacade.class);
        mvc = standaloneSetup(new SysUserController(sysUserFacade))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "?page=1", "?pageSize=20"})
    void rejectsMissingPagination(String queryString) throws Exception {
        mvc.perform(get(USER_PATH + "/page" + queryString))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(1000));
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
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(1000));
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
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(1000));
        mvc.perform(jsonPost("/create", Map.of("sysUserCode", "  " + "a".repeat(51) + "  ",
                        "sysUserName", "测试用户", "sysUserPwd", TEST_PASSWORD)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(1000));
        verifyNoInteractions(sysUserFacade);
    }

    @ParameterizedTest
    @ValueSource(strings = {"invalid", "   "})
    void rejectsInvalidEmailOnCreateAndUpdate(String email) throws Exception {
        mvc.perform(jsonPost("/create", Map.of("sysUserCode", "test-user", "sysUserName", "测试用户",
                        "sysUserPwd", TEST_PASSWORD, "sysUserEmail", email)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(1000));
        mvc.perform(jsonPost("/update-by-id", Map.of("sysUserId", "test-user", "sysUserName", "测试用户",
                        "sysUserEmail", email)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(1000));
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
                .thenReturn(R.fail(ResultCode.RESOURCE_CONFLICT.getCode(), "登录账号已存在"));

        mvc.perform(jsonPost("/create", Map.of("sysUserCode", "test-user", "sysUserName", "测试用户",
                        "sysUserPwd", TEST_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(3002))
                .andExpect(jsonPath("$.message").value("登录账号已存在"));
    }

    @Test
    void returnsUserDetailForGetById() throws Exception {
        var user = new SysUser();
        user.setSysUserId(USER_ID);
        user.setSysUserName("测试用户");
        var detail = Mappers.getMapper(SysUserConvert.class).toDetail(user);
        when(sysUserFacade.doGetById(USER_ID)).thenReturn(detail);

        mvc.perform(get(USER_PATH + "/get-by-id").param("sysUserId", USER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.sysUserId").value(USER_ID))
                .andExpect(jsonPath("$.data.sysUserName").value("测试用户"));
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
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(1000));
        verifyNoInteractions(sysUserFacade);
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
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(1001));
        mvc.perform(get(USER_PATH + "/get-by-id").param("sysUserId", " "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(1000));
        mvc.perform(post(USER_PATH + "/delete-by-id"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(1001));
        mvc.perform(post(USER_PATH + "/delete-by-id").param("sysUserId", " "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(1000));
        for (var request : WRITE_REQUESTS_BY_ID.entrySet()) {
            var body = new HashMap<String, Object>(request.getValue());
            mvc.perform(jsonPost(request.getKey(), body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value(1000));
            body.put("sysUserId", " ");
            mvc.perform(jsonPost(request.getKey(), body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value(1000));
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
                .andExpect(jsonPath("$.code").value(3001))
                .andExpect(jsonPath("$.message").value(ResultCode.RESOURCE_NOT_FOUND.getMessage()));
        verify(sysUserFacade).doGetById(userId);
        mvc.perform(post(USER_PATH + "/delete-by-id").param("sysUserId", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(3001));
        verify(sysUserFacade).doDeleteById(userId);
        for (var request : WRITE_REQUESTS_BY_ID.entrySet()) {
            var body = new HashMap<String, Object>(request.getValue());
            body.put("sysUserId", userId);
            mvc.perform(jsonPost(request.getKey(), body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(3001));
        }
    }

    private MockHttpServletRequestBuilder jsonPost(String action, Map<String, ?> body) {
        return post(USER_PATH + action)
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(body));
    }
}
