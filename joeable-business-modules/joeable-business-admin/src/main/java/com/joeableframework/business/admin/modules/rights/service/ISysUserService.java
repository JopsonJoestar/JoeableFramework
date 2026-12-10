package com.joeableframework.business.admin.modules.rights.service;

import com.joeableframework.business.admin.modules.rights.domain.dto.param.SysUserPageQuery;
import com.joeableframework.business.admin.modules.rights.domain.entity.SysUser;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.mybatisplus.service.ICrudService;

public interface ISysUserService extends ICrudService<SysUser> {

    PageResult<SysUser> listPage(SysUserPageQuery query);

    boolean existsCode(String sysUserCode);

    boolean updateEntityById(SysUser user);

    boolean updateEnabledById(SysUser user, Boolean enabled);

    boolean updatePwdHashById(SysUser user, String pwdHash);
}
