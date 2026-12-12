package com.joeableframework.admin.modules.system.controller;

import com.joeableframework.admin.modules.system.domain.dto.param.LoginParam;
import com.joeableframework.admin.modules.system.domain.dto.result.LoginResult;
import com.joeableframework.admin.modules.system.facade.ILoginFacade;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/system/login")
@RequiredArgsConstructor
public class LoginController {

    private static final Map<Integer, HttpStatus> HTTP_STATUS = Map.of(
            ResultCode.UNAUTHENTICATED.getCode(), HttpStatus.UNAUTHORIZED,
            ResultCode.FORBIDDEN.getCode(), HttpStatus.FORBIDDEN,
            ResultCode.RESOURCE_CONFLICT.getCode(), HttpStatus.CONFLICT);

    private final ILoginFacade loginFacade;
    private final DefaultBearerTokenResolver tokenResolver = new DefaultBearerTokenResolver();
    private final SecurityContextLogoutHandler logoutHandler = new SecurityContextLogoutHandler();

    @PostMapping("/sign-in")
    public ResponseEntity<R<LoginResult>> doLogin(@Valid @RequestBody LoginParam param, HttpServletRequest request) {
        return response(loginFacade.doLogin(param, request.getRemoteAddr()));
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
        R<Void> result = loginFacade.doLogout(accessToken);
        if (result.getCode().equals(ResultCode.SUCCESS.getCode())) {
            logoutHandler.logout(request, response, authentication);
        }
        return response(result);
    }

    private static <T> ResponseEntity<R<T>> response(R<T> result) {
        HttpStatus status = HTTP_STATUS.getOrDefault(result.getCode(), HttpStatus.OK);
        return ResponseEntity.status(status).cacheControl(CacheControl.noStore()).body(result);
    }
}
