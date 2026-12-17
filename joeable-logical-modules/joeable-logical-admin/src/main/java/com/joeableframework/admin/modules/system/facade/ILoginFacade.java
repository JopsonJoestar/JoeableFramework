package com.joeableframework.admin.modules.system.facade;

import com.joeableframework.admin.modules.rights.domain.entity.SysUser;
import com.joeableframework.admin.modules.system.domain.audit.LoginAuditContext;
import com.joeableframework.admin.modules.system.domain.dto.param.LoginParam;
import com.joeableframework.admin.modules.system.domain.dto.result.LoginContextResult;
import com.joeableframework.admin.modules.system.domain.dto.result.LoginResult;
import com.joeableframework.core.domain.result.R;
import org.jspecify.annotations.Nullable;

public interface ILoginFacade {

    R<LoginResult> doLogin(LoginParam param, LoginAuditContext audit);

    /** 登录与本人改密共用失败计数。无需计数或写入成功时返回 true，版本冲突时返回 false。 */
    boolean recordPasswordFailure(@Nullable SysUser sysUser);

    R<LoginContextResult> doGetContext();

    R<Void> doLogout(@Nullable String accessToken, LoginAuditContext audit);
}
