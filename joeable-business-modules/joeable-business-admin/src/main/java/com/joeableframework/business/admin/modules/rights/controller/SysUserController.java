package com.joeableframework.business.admin.modules.rights.controller;

import com.joeableframework.business.admin.modules.rights.domain.dto.param.SysUserChangeEnabledParam;
import com.joeableframework.business.admin.modules.rights.domain.dto.param.SysUserCreateParam;
import com.joeableframework.business.admin.modules.rights.domain.dto.param.SysUserDeleteByIdParam;
import com.joeableframework.business.admin.modules.rights.domain.dto.param.SysUserPageQuery;
import com.joeableframework.business.admin.modules.rights.domain.dto.param.SysUserResetPwdParam;
import com.joeableframework.business.admin.modules.rights.domain.dto.param.SysUserUpdateParam;
import com.joeableframework.business.admin.modules.rights.domain.dto.result.SysUserDetail;
import com.joeableframework.business.admin.modules.rights.domain.dto.result.SysUserRow;
import com.joeableframework.business.admin.modules.rights.facade.ISysUserFacade;
import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.logging.SysLog;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/sys-user")
@RequiredArgsConstructor
public class SysUserController {

    private final ISysUserFacade sysUserFacade;

    @GetMapping(RequestPathConstant.PAGE)
    public R<PageResult<SysUserRow>> doPageGrid(@Valid @ModelAttribute SysUserPageQuery query) {
        return R.ok(sysUserFacade.doPageGrid(query));
    }

    @GetMapping(RequestPathConstant.GET_BY_ID)
    public R<SysUserDetail> doGetById(@RequestParam("sysUserId") @NotBlank String sysUserId) {
        SysUserDetail detail = sysUserFacade.doGetById(sysUserId);
        if (detail == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        return R.ok(detail);
    }

    @PostMapping(RequestPathConstant.CREATE)
    @SysLog(value = "新增用户", module = "系统用户")
    public R<String> doCreate(@Valid @RequestBody SysUserCreateParam param) {
        return sysUserFacade.doCreate(param);
    }

    @PostMapping(RequestPathConstant.UPDATE_BY_ID)
    @SysLog(value = "编辑用户", module = "系统用户")
    public R<String> doUpdateById(@Valid @RequestBody SysUserUpdateParam param) {
        return sysUserFacade.doUpdateById(param);
    }

    @PostMapping(RequestPathConstant.ENABLED)
    @SysLog(value = "启停用户", module = "系统用户")
    public R<Boolean> doEnabledById(@Valid @RequestBody SysUserChangeEnabledParam param) {
        return sysUserFacade.doEnabledById(param);
    }

    @PostMapping("/reset-pwd")
    @SysLog(value = "重置用户密码", module = "系统用户")
    public R<Void> doResetPwd(@Valid @RequestBody SysUserResetPwdParam param) {
        return sysUserFacade.doResetPwd(param);
    }

    @PostMapping(RequestPathConstant.DELETE_BY_ID)
    @SysLog(value = "删除用户", module = "系统用户")
    public R<Void> doDeleteById(@Valid @RequestBody SysUserDeleteByIdParam param) {
        return sysUserFacade.doDeleteById(param.getSysUserId());
    }
}
