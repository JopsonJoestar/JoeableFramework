package com.joeableframework.admin.modules.rights.facade;

import com.joeableframework.admin.modules.rights.domain.dto.param.SysOrgCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysOrgEnabledParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysOrgUpdateParam;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysOrgRow;
import com.joeableframework.core.domain.result.R;

import java.util.List;

public interface ISysOrgFacade {

    R<List<SysOrgRow>> doGetTree();

    R<List<SysOrgRow>> doListOptions();

    R<SysOrgRow> doGetById(String sysOrgId);

    R<String> doCreate(SysOrgCreateParam param);

    R<String> doUpdateById(SysOrgUpdateParam param);

    R<Boolean> doEnabledById(SysOrgEnabledParam param);

    R<Void> doDeleteById(String sysOrgId);
}
