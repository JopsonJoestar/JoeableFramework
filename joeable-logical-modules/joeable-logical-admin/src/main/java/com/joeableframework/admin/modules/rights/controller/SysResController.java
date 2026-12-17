package com.joeableframework.admin.modules.rights.controller;

import com.joeableframework.admin.common.enums.SysResTreeEnum;
import com.joeableframework.admin.common.validation.RequiredId;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResEnabledParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResImportParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResUpdateParam;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResDetail;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResImportResult;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResManageTree;
import com.joeableframework.admin.modules.rights.facade.ISysResFacade;
import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.security.annotation.HasRole;
import com.joeableframework.security.constant.SecurityConstant;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/rights/sys-res")
@HasRole(SecurityConstant.ADMINISTRATOR)
@RequiredArgsConstructor
public class SysResController {

    private final ISysResFacade sysResFacade;

    @GetMapping(RequestPathConstant.TREE)
    public R<SysResManageTree> doGetTree(@RequestParam("treeCode") SysResTreeEnum treeCode) {
        return R.ok(sysResFacade.doGetTree(treeCode));
    }

    @GetMapping(RequestPathConstant.GET_BY_ID)
    public R<SysResDetail> doGetById(@RequestParam("sysResId") @RequiredId String sysResId) {
        SysResDetail detail = sysResFacade.doGetById(sysResId);
        return detail == null ? R.fail(ResultCode.RESOURCE_NOT_FOUND) : R.ok(detail);
    }

    @PostMapping(RequestPathConstant.CREATE)
    @SysLog(value = "新增资源", module = "系统资源")
    public R<String> doCreate(@Valid @RequestBody SysResCreateParam param) {
        return sysResFacade.doCreate(param);
    }

    @PostMapping(RequestPathConstant.UPDATE_BY_ID)
    @SysLog(value = "修改资源", module = "系统资源")
    public R<String> doUpdateById(@Valid @RequestBody SysResUpdateParam param) {
        return sysResFacade.doUpdateById(param);
    }

    @PostMapping(RequestPathConstant.ENABLED)
    @SysLog(value = "启停资源", module = "系统资源")
    public R<Boolean> doEnabledById(@Valid @RequestBody SysResEnabledParam param) {
        return sysResFacade.doEnabledById(param);
    }

    @PostMapping(RequestPathConstant.DELETE_BY_ID)
    @SysLog(value = "删除资源", module = "系统资源")
    public R<Void> doDeleteById(@RequestParam("sysResId") @RequiredId String sysResId) {
        return sysResFacade.doDeleteById(sysResId);
    }

    @PostMapping(RequestPathConstant.IMPORT)
    @SysLog(value = "导入资源", module = "系统资源")
    public R<SysResImportResult> doImport(@Valid @RequestBody SysResImportParam param) {
        return sysResFacade.doImport(param);
    }
}
