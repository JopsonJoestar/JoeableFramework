package com.joeableframework.admin.modules.rights.controller;

import com.joeableframework.admin.common.validation.RequiredId;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysUserCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysUserEnabledParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysUserPageQuery;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysUserResetPwdParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysUserUpdateParam;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysUserDetail;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysUserRow;
import com.joeableframework.admin.modules.rights.facade.ISysUserAvatarFacade;
import com.joeableframework.admin.modules.rights.facade.ISysUserFacade;
import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.security.annotation.HasPermission;
import com.joeableframework.security.annotation.IsAuthenticated;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

@RestController
@RequestMapping("/rights/sys-user")
@RequiredArgsConstructor
public class SysUserController {

    private final ISysUserFacade sysUserFacade;
    private final ISysUserAvatarFacade sysUserAvatarFacade;

    @IsAuthenticated
    @GetMapping("/avatar")
    public void doGetAvatar(@RequestParam("sysUserId") @RequiredId String sysUserId,
                            @RequestParam(value = "thumbnail", defaultValue = "false") Boolean thumbnail,
                            HttpServletResponse response) throws IOException {
        sysUserAvatarFacade.doGetAvatar(sysUserId, thumbnail, response);
    }

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Admin:Rights:SysUser:Page")
    public R<PageResult<SysUserRow>> doPageGrid(@Valid @ModelAttribute SysUserPageQuery query) {
        return R.ok(sysUserFacade.doPageGrid(query));
    }

    @GetMapping(RequestPathConstant.GET_BY_ID)
    @HasPermission("Admin:Rights:SysUser:GetById")
    public R<SysUserDetail> doGetById(@RequestParam("sysUserId") @RequiredId String sysUserId) {
        SysUserDetail detail = sysUserFacade.doGetById(sysUserId);
        if (detail == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        return R.ok(detail);
    }

    @PostMapping(RequestPathConstant.CREATE)
    @HasPermission("Admin:Rights:SysUser:Create")
    @SysLog(value = "新增用户", module = "系统用户")
    public R<String> doCreate(@Valid @RequestBody SysUserCreateParam param) {
        return sysUserFacade.doCreate(param);
    }

    @PostMapping(RequestPathConstant.UPDATE_BY_ID)
    @HasPermission("Admin:Rights:SysUser:UpdateById")
    @SysLog(value = "编辑用户", module = "系统用户")
    public R<String> doUpdateById(@Valid @RequestBody SysUserUpdateParam param) {
        return sysUserFacade.doUpdateById(param);
    }

    @PostMapping(RequestPathConstant.ENABLED)
    @HasPermission("Admin:Rights:SysUser:Enabled")
    @SysLog(value = "启停用户", module = "系统用户")
    public R<Boolean> doEnabledById(@Valid @RequestBody SysUserEnabledParam param) {
        return sysUserFacade.doEnabledById(param);
    }

    @PostMapping("/reset-pwd")
    @HasPermission("Admin:Rights:SysUser:ResetPwd")
    @SysLog(value = "重置用户密码", module = "系统用户")
    public R<Void> doResetPwd(@Valid @RequestBody SysUserResetPwdParam param) {
        return sysUserFacade.doResetPwd(param);
    }

    @PostMapping(RequestPathConstant.DELETE_BY_ID)
    @HasPermission("Admin:Rights:SysUser:DeleteById")
    @SysLog(value = "删除用户", module = "系统用户")
    public R<Void> doDeleteById(@RequestParam("sysUserId") @RequiredId String sysUserId) {
        return sysUserFacade.doDeleteById(sysUserId);
    }
}
