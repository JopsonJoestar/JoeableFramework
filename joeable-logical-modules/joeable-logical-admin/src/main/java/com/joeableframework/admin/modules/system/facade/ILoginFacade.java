package com.joeableframework.admin.modules.system.facade;

import com.joeableframework.admin.modules.system.domain.dto.param.LoginParam;
import com.joeableframework.admin.modules.system.domain.dto.result.LoginContextResult;
import com.joeableframework.admin.modules.system.domain.dto.result.LoginResult;
import com.joeableframework.core.domain.result.R;
import org.jspecify.annotations.Nullable;

public interface ILoginFacade {

    R<LoginResult> doLogin(LoginParam param, String loginIp);

    R<LoginContextResult> doGetContext();

    R<Void> doLogout(@Nullable String accessToken);
}
