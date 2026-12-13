package com.joeableframework.admin.modules.rights.controller;

import com.joeableframework.admin.common.enums.SysResTreeEnum;
import com.joeableframework.admin.common.validation.RequiredId;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRoleAuthSaveParam;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResTreeOption;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysRoleAuthTree;
import com.joeableframework.admin.modules.rights.facade.ISysRoleAuthFacade;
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
@RequestMapping("/rights/sys-role-auth")
@RequiredArgsConstructor
public class SysRoleAuthController {

    private final ISysRoleAuthFacade sysRoleAuthFacade;

    @GetMapping("/tree-options")
    @HasPermission("Admin:Rights:SysRoleAuth:Tree")
    public R<List<SysResTreeOption>> doListTreeOptions() {
        return R.ok(sysRoleAuthFacade.doListTreeOptions());
    }

    @GetMapping(RequestPathConstant.TREE)
    @HasPermission("Admin:Rights:SysRoleAuth:Tree")
    public R<SysRoleAuthTree> doGetTree(@RequestParam("sysRoleId") @RequiredId String sysRoleId,
                                         @RequestParam("treeCode") SysResTreeEnum treeCode) {
        return sysRoleAuthFacade.doGetTree(sysRoleId, treeCode);
    }

    @PostMapping("/save")
    @HasPermission("Admin:Rights:SysRoleAuth:Save")
    @SysLog(value = "保存角色授权", module = "系统角色授权")
    public R<Void> doSave(@Valid @RequestBody SysRoleAuthSaveParam param) {
        return sysRoleAuthFacade.doSave(param);
    }
}
