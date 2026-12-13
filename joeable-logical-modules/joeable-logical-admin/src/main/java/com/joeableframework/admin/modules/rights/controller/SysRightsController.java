package com.joeableframework.admin.modules.rights.controller;

import com.joeableframework.admin.common.validation.RequiredId;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRightsCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRightsEnabledParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRightsUpdateParam;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysRightsOptions;
import com.joeableframework.admin.modules.rights.facade.ISysRightsFacade;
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

@RestController
@RequestMapping("/rights/sys-rights")
@RequiredArgsConstructor
public class SysRightsController {

    private final ISysRightsFacade sysRightsFacade;

    @GetMapping(RequestPathConstant.LIST)
    @HasPermission("Admin:Rights:SysRights:List")
    public R<SysRightsOptions> doList(@RequestParam("sysUserId") @RequiredId String sysUserId) {
        return sysRightsFacade.doList(sysUserId);
    }

    @PostMapping(RequestPathConstant.CREATE)
    @HasPermission("Admin:Rights:SysRights:Create")
    @SysLog(value = "新增权限身份", module = "系统权限身份")
    public R<String> doCreate(@Valid @RequestBody SysRightsCreateParam param) {
        return sysRightsFacade.doCreate(param);
    }

    @PostMapping(RequestPathConstant.UPDATE_BY_ID)
    @HasPermission("Admin:Rights:SysRights:UpdateById")
    @SysLog(value = "修改权限身份", module = "系统权限身份")
    public R<String> doUpdateById(@Valid @RequestBody SysRightsUpdateParam param) {
        return sysRightsFacade.doUpdateById(param);
    }

    @PostMapping(RequestPathConstant.ENABLED)
    @HasPermission("Admin:Rights:SysRights:Enabled")
    @SysLog(value = "启停权限身份", module = "系统权限身份")
    public R<Boolean> doEnabledById(@Valid @RequestBody SysRightsEnabledParam param) {
        return sysRightsFacade.doEnabledById(param);
    }

    @PostMapping(RequestPathConstant.DELETE_BY_ID)
    @HasPermission("Admin:Rights:SysRights:DeleteById")
    @SysLog(value = "删除权限身份", module = "系统权限身份")
    public R<Void> doDeleteById(@RequestParam("sysRightsId") @RequiredId String sysRightsId) {
        return sysRightsFacade.doDeleteById(sysRightsId);
    }
}
