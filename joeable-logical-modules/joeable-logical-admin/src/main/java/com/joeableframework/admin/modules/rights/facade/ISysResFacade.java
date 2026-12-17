package com.joeableframework.admin.modules.rights.facade;

import com.joeableframework.admin.common.enums.SysResTreeEnum;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResEnabledParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResImportParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResUpdateParam;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResDetail;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResImportResult;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResManageTree;
import com.joeableframework.core.domain.result.R;
import org.jspecify.annotations.Nullable;

public interface ISysResFacade {

    SysResManageTree doGetTree(SysResTreeEnum treeCode);

    @Nullable SysResDetail doGetById(String sysResId);

    R<String> doCreate(SysResCreateParam param);

    R<String> doUpdateById(SysResUpdateParam param);

    R<Boolean> doEnabledById(SysResEnabledParam param);

    R<Void> doDeleteById(String sysResId);

    R<SysResImportResult> doImport(SysResImportParam param);
}
