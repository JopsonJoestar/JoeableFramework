package com.joeableframework.admin.modules.rights.facade;

import com.joeableframework.admin.common.enums.SysResTreeEnum;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRoleAuthSaveParam;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResTreeOption;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysRoleAuthTree;
import com.joeableframework.core.domain.result.R;

import java.util.List;

public interface ISysRoleAuthFacade {

    List<SysResTreeOption> doListTreeOptions();

    R<SysRoleAuthTree> doGetTree(String sysRoleId, SysResTreeEnum treeCode);

    R<Void> doSave(SysRoleAuthSaveParam param);
}
