package com.joeableframework.admin.modules.system.controller;

import com.joeableframework.admin.common.constant.AdminConstant;
import com.joeableframework.admin.modules.system.domain.dto.param.ProfileChangePwdParam;
import com.joeableframework.admin.modules.system.domain.dto.param.ProfileUpdateParam;
import com.joeableframework.admin.modules.system.domain.dto.result.ProfileDetail;
import com.joeableframework.admin.modules.system.facade.IProfileFacade;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ValidationResult;
import com.joeableframework.core.exception.InvalidArgumentException;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.security.annotation.IsAuthenticated;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/system/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final IProfileFacade profileFacade;

    @IsAuthenticated
    @GetMapping("/detail")
    public R<ProfileDetail> doGetDetail() {
        return R.ok(profileFacade.doGetDetail());
    }

    @IsAuthenticated
    @PostMapping("/update")
    @SysLog(value = "修改个人资料", module = "个人中心")
    public R<Void> doUpdate(@Valid @RequestBody ProfileUpdateParam param) {
        return profileFacade.doUpdate(param);
    }

    @IsAuthenticated
    @PostMapping("/change-pwd")
    @SysLog(value = "修改本人密码", module = "个人中心")
    public R<ValidationResult> doChangePwd(@Valid @RequestBody ProfileChangePwdParam param) {
        if (param.getOldPassword().getBytes(StandardCharsets.UTF_8).length > AdminConstant.PASSWORD_MAX_BYTES) {
            throw new InvalidArgumentException("oldPassword", "原密码的 UTF-8 编码最多 72 字节");
        }
        return profileFacade.doChangePwd(param);
    }

    @IsAuthenticated
    @PostMapping(value = "/upload-avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @SysLog(value = "更换头像", module = "个人中心")
    public R<String> doUploadAvatar(@RequestParam("file") MultipartFile file) {
        return profileFacade.doUploadAvatar(file);
    }

    @IsAuthenticated
    @GetMapping("/avatar")
    public void doGetAvatar(HttpServletResponse response) throws IOException {
        profileFacade.doGetAvatar(response);
    }

    @IsAuthenticated
    @PostMapping("/reset-avatar")
    @SysLog(value = "恢复默认头像", module = "个人中心")
    public R<Void> doResetAvatar() {
        return profileFacade.doResetAvatar();
    }
}
