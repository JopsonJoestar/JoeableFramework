package com.joeableframework.admin.modules.system.controller;

import com.joeableframework.admin.common.constant.AdminConstant;
import com.joeableframework.admin.modules.system.domain.audit.LoginAuditContext;
import com.joeableframework.admin.modules.system.domain.dto.param.LoginParam;
import com.joeableframework.admin.modules.system.domain.dto.result.LoginContextResult;
import com.joeableframework.admin.modules.system.domain.dto.result.LoginResult;
import com.joeableframework.admin.modules.system.facade.ILoginFacade;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.InvalidArgumentException;
import com.joeableframework.security.annotation.IsAuthenticated;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/system/login")
@RequiredArgsConstructor
public class LoginController {

    private final ILoginFacade loginFacade;
    private final DefaultBearerTokenResolver tokenResolver = new DefaultBearerTokenResolver();
    private final SecurityContextLogoutHandler logoutHandler = new SecurityContextLogoutHandler();

    @PostMapping("/sign-in")
    public ResponseEntity<R<LoginResult>> doLogin(@Valid @RequestBody LoginParam param, HttpServletRequest request) {
        String password = param.getSysUserPwd();
        boolean hasPasswordFields = param.getSysUserCode() != null || password != null;
        boolean hasTicketFields = param.getLoginTicket() != null || param.getSysRightsId() != null;
        if (hasPasswordFields == hasTicketFields) {
            throw new InvalidArgumentException(null, "请提交用户代码和密码，或登录票据和权限身份，不能混用");
        }
        if (hasPasswordFields) {
            if (!StringUtils.hasText(param.getSysUserCode())) {
                throw new InvalidArgumentException("sysUserCode", "用户代码不能为空");
            }
            if (!StringUtils.hasText(password)) {
                throw new InvalidArgumentException("sysUserPwd", "密码不能为空");
            }
            if (password.getBytes(StandardCharsets.UTF_8).length > AdminConstant.PASSWORD_MAX_BYTES) {
                throw new InvalidArgumentException("sysUserPwd", "密码的 UTF-8 编码最多 72 字节");
            }
        } else {
            if (!StringUtils.hasText(param.getLoginTicket())) {
                throw new InvalidArgumentException("loginTicket", "登录票据不能为空");
            }
            if (!StringUtils.hasText(param.getSysRightsId())) {
                throw new InvalidArgumentException("sysRightsId", "请选择权限身份");
            }
        }
        // 仅在入参校验完成后开始记录。事务异常也由统一响应提供最终业务码。
        var audit = new LoginAuditContext();
        audit.setLoginIp(request.getRemoteAddr());
        audit.setSysUserCode(param.getSysUserCode());
        request.setAttribute(LoginAuditContext.class.getName(), audit);
        return response(loginFacade.doLogin(param, audit));
    }

    @IsAuthenticated
    @GetMapping("/context")
    public ResponseEntity<R<LoginContextResult>> doGetContext() {
        return response(loginFacade.doGetContext());
    }

    @PostMapping("/sign-out")
    public ResponseEntity<R<Void>> doLogout(HttpServletRequest request, HttpServletResponse response,
                                            @Nullable Authentication authentication) {
        String accessToken;
        try {
            accessToken = tokenResolver.resolve(request);
        } catch (OAuth2AuthenticationException invalid) {
            return response(R.fail(ResultCode.UNAUTHENTICATED));
        }
        var audit = new LoginAuditContext();
        R<Void> result = loginFacade.doLogout(accessToken, audit);
        if (audit.getSysUserId() != null) {
            audit.setLoginIp(request.getRemoteAddr());
            request.setAttribute(LoginAuditContext.class.getName(), audit);
        }
        if (result.getCode().equals(ResultCode.SUCCESS.getCode())) {
            logoutHandler.logout(request, response, authentication);
        }
        return response(result);
    }

    private static <T> ResponseEntity<R<T>> response(R<T> result) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(result);
    }
}
