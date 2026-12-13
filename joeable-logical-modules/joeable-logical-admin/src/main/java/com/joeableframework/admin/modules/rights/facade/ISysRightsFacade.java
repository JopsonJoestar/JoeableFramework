package com.joeableframework.admin.modules.rights.facade;

import com.joeableframework.admin.modules.rights.domain.dto.param.SysRightsCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRightsEnabledParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRightsUpdateParam;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysRightsOptions;
import com.joeableframework.core.domain.result.R;

public interface ISysRightsFacade {

    R<SysRightsOptions> doList(String sysUserId);

    R<String> doCreate(SysRightsCreateParam param);

    R<String> doUpdateById(SysRightsUpdateParam param);

    R<Boolean> doEnabledById(SysRightsEnabledParam param);

    R<Void> doDeleteById(String sysRightsId);
}
