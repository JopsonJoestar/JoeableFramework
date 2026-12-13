package com.joeableframework.admin.modules.rights.facade;

import com.joeableframework.admin.modules.rights.domain.dto.param.SysRoleCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRoleEnabledParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRoleUpdateParam;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysRoleRow;
import com.joeableframework.core.domain.result.R;

import java.util.List;

public interface ISysRoleFacade {

    R<List<SysRoleRow>> doGetTree();

    R<SysRoleRow> doGetById(String sysRoleId);

    R<String> doCreate(SysRoleCreateParam param);

    R<String> doUpdateById(SysRoleUpdateParam param);

    R<Boolean> doEnabledById(SysRoleEnabledParam param);

    R<Void> doDeleteById(String sysRoleId);
}
