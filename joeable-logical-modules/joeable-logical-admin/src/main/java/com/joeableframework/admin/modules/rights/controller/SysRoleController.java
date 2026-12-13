package com.joeableframework.admin.modules.rights.controller;

import com.joeableframework.admin.common.validation.RequiredId;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRoleCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRoleEnabledParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRoleUpdateParam;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysRoleRow;
import com.joeableframework.admin.modules.rights.facade.ISysRoleFacade;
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
@RequestMapping("/rights/sys-role")
@RequiredArgsConstructor
public class SysRoleController {

    private final ISysRoleFacade sysRoleFacade;

    @GetMapping(RequestPathConstant.TREE)
    @HasPermission("Admin:Rights:SysRole:Tree")
    public R<List<SysRoleRow>> doGetTree() {
        return sysRoleFacade.doGetTree();
    }

    @GetMapping(RequestPathConstant.GET_BY_ID)
    @HasPermission("Admin:Rights:SysRole:GetById")
    public R<SysRoleRow> doGetById(@RequestParam("sysRoleId") @RequiredId String sysRoleId) {
        return sysRoleFacade.doGetById(sysRoleId);
    }

    @PostMapping(RequestPathConstant.CREATE)
    @HasPermission("Admin:Rights:SysRole:Create")
    @SysLog(value = "新增角色", module = "系统角色")
    public R<String> doCreate(@Valid @RequestBody SysRoleCreateParam param) {
        return sysRoleFacade.doCreate(param);
    }

    @PostMapping(RequestPathConstant.UPDATE_BY_ID)
    @HasPermission("Admin:Rights:SysRole:UpdateById")
    @SysLog(value = "修改角色", module = "系统角色")
    public R<String> doUpdateById(@Valid @RequestBody SysRoleUpdateParam param) {
        return sysRoleFacade.doUpdateById(param);
    }

    @PostMapping(RequestPathConstant.ENABLED)
    @HasPermission("Admin:Rights:SysRole:Enabled")
    @SysLog(value = "启停角色", module = "系统角色")
    public R<Boolean> doEnabledById(@Valid @RequestBody SysRoleEnabledParam param) {
        return sysRoleFacade.doEnabledById(param);
    }

    @PostMapping(RequestPathConstant.DELETE_BY_ID)
    @HasPermission("Admin:Rights:SysRole:DeleteById")
    @SysLog(value = "删除角色", module = "系统角色")
    public R<Void> doDeleteById(@RequestParam("sysRoleId") @RequiredId String sysRoleId) {
        return sysRoleFacade.doDeleteById(sysRoleId);
    }
}
