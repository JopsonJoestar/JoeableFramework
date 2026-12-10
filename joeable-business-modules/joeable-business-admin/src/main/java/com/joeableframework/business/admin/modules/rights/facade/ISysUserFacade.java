package com.joeableframework.business.admin.modules.rights.facade;

import com.joeableframework.business.admin.modules.rights.domain.dto.param.SysUserChangeEnabledParam;
import com.joeableframework.business.admin.modules.rights.domain.dto.param.SysUserCreateParam;
import com.joeableframework.business.admin.modules.rights.domain.dto.param.SysUserPageQuery;
import com.joeableframework.business.admin.modules.rights.domain.dto.param.SysUserResetPwdParam;
import com.joeableframework.business.admin.modules.rights.domain.dto.param.SysUserUpdateParam;
import com.joeableframework.business.admin.modules.rights.domain.dto.result.SysUserDetail;
import com.joeableframework.business.admin.modules.rights.domain.dto.result.SysUserRow;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import org.jspecify.annotations.Nullable;

public interface ISysUserFacade {

    PageResult<SysUserRow> doPageGrid(SysUserPageQuery query);

    @Nullable SysUserDetail doGetById(String sysUserId);

    R<String> doCreate(SysUserCreateParam param);

    R<String> doUpdateById(SysUserUpdateParam param);

    R<Boolean> doEnabledById(SysUserChangeEnabledParam param);

    R<Void> doResetPwd(SysUserResetPwdParam param);

    R<Void> doDeleteById(String sysUserId);
}
