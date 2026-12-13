package com.joeableframework.admin.modules.rights.controller;

import com.joeableframework.admin.common.validation.RequiredId;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysOrgCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysOrgEnabledParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysOrgUpdateParam;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysOrgRow;
import com.joeableframework.admin.modules.rights.facade.ISysOrgFacade;
import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.security.annotation.HasPermission;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/rights/sys-org")
@RequiredArgsConstructor
public class SysOrgController {

    private final ISysOrgFacade sysOrgFacade;

    @GetMapping("/options")
    @HasPermission("Admin:Rights:SysUser:Page")
    public R<List<SysOrgRow>> doListOptions() {
        return sysOrgFacade.doListOptions();
    }

    @GetMapping(RequestPathConstant.TREE)
    @HasPermission("Admin:Rights:SysOrg:Tree")
    public R<List<SysOrgRow>> doGetTree() {
        return sysOrgFacade.doGetTree();
    }

    @GetMapping(RequestPathConstant.GET_BY_ID)
    @HasPermission("Admin:Rights:SysOrg:GetById")
    public R<SysOrgRow> doGetById(@RequestParam("sysOrgId") @RequiredId String sysOrgId) {
        return sysOrgFacade.doGetById(sysOrgId);
    }

    @PostMapping(RequestPathConstant.CREATE)
    @HasPermission("Admin:Rights:SysOrg:Create")
    @SysLog(value = "新增组织", module = "系统组织")
    public R<String> doCreate(@Valid @RequestBody SysOrgCreateParam param) {
        return sysOrgFacade.doCreate(param);
    }

    @PostMapping(RequestPathConstant.UPDATE_BY_ID)
    @HasPermission("Admin:Rights:SysOrg:UpdateById")
    @SysLog(value = "修改组织", module = "系统组织")
    public R<String> doUpdateById(@Valid @RequestBody SysOrgUpdateParam param) {
        return sysOrgFacade.doUpdateById(param);
    }

    @PostMapping(RequestPathConstant.ENABLED)
    @HasPermission("Admin:Rights:SysOrg:Enabled")
    @SysLog(value = "启停组织", module = "系统组织")
    public R<Boolean> doEnabledById(@Valid @RequestBody SysOrgEnabledParam param) {
        return sysOrgFacade.doEnabledById(param);
    }

    @PostMapping(RequestPathConstant.DELETE_BY_ID)
    @HasPermission("Admin:Rights:SysOrg:DeleteById")
    @SysLog(value = "删除组织", module = "系统组织")
    public R<Void> doDeleteById(@RequestParam("sysOrgId") @RequiredId String sysOrgId) {
        return sysOrgFacade.doDeleteById(sysOrgId);
    }
}
