package com.joeableframework.admin.modules.system.controller;

import com.joeableframework.admin.modules.system.domain.dto.param.LoginParam;
import com.joeableframework.admin.modules.system.domain.dto.result.LoginResult;
import com.joeableframework.admin.modules.system.facade.ILoginFacade;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/system/login")
@RequiredArgsConstructor
public class LoginController {

    private static final String BEARER = "Bearer ";

    private final ILoginFacade loginFacade;

    @PostMapping("/sign-in")
    public ResponseEntity<R<LoginResult>> doLogin(@Valid @RequestBody LoginParam param, HttpServletRequest request) {
        R<LoginResult> result = loginFacade.doLogin(param, request.getRemoteAddr());
        HttpStatus status = HttpStatus.OK;
        if (result.getCode().equals(ResultCode.UNAUTHENTICATED.getCode())) {
            status = HttpStatus.UNAUTHORIZED;
        } else if (result.getCode().equals(ResultCode.FORBIDDEN.getCode())) {
            status = HttpStatus.FORBIDDEN;
        } else if (result.getCode().equals(ResultCode.RESOURCE_CONFLICT.getCode())) {
            status = HttpStatus.CONFLICT;
        }
        return ResponseEntity.status(status).cacheControl(CacheControl.noStore()).body(result);
    }

    @PostMapping("/sign-out")
    public ResponseEntity<R<Void>> doLogout(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) @Nullable String authorization) {
        String accessToken = null;
        if (authorization != null && authorization.regionMatches(true, 0, BEARER, 0, BEARER.length())) {
            accessToken = authorization.substring(BEARER.length());
        }
        R<Void> result = loginFacade.doLogout(accessToken);
        HttpStatus status = result.getCode().equals(ResultCode.SUCCESS.getCode())
                ? HttpStatus.OK : HttpStatus.UNAUTHORIZED;
        return ResponseEntity.status(status).cacheControl(CacheControl.noStore()).body(result);
    }
}
