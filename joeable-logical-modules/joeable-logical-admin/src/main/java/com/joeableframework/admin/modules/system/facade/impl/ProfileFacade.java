package com.joeableframework.admin.modules.system.facade.impl;

import com.joeableframework.admin.common.constant.AdminConstant;
import com.joeableframework.admin.modules.basedata.file.SysFileUploadOptions;
import com.joeableframework.admin.modules.basedata.file.SysFileUploader;
import com.joeableframework.admin.modules.rights.credential.AccountCredentialRevoker;
import com.joeableframework.admin.modules.rights.domain.entity.SysUser;
import com.joeableframework.admin.modules.rights.event.SysUserDisplayChanged;
import com.joeableframework.admin.modules.rights.facade.ISysUserAvatarFacade;
import com.joeableframework.admin.modules.rights.service.ISysUserService;
import com.joeableframework.admin.modules.system.avatar.AvatarImageProcessor;
import com.joeableframework.admin.modules.system.convert.ProfileConvert;
import com.joeableframework.admin.modules.system.domain.dto.param.ProfileChangePwdParam;
import com.joeableframework.admin.modules.system.domain.dto.param.ProfileUpdateParam;
import com.joeableframework.admin.modules.system.domain.dto.result.ProfileDetail;
import com.joeableframework.admin.modules.system.facade.ILoginFacade;
import com.joeableframework.admin.modules.system.facade.IProfileFacade;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.domain.result.ValidationError;
import com.joeableframework.core.domain.result.ValidationResult;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.security.principal.LoginUserDetails;
import com.joeableframework.security.util.SecurityUtil;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AccountStatusException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@Service
public class ProfileFacade implements IProfileFacade {

    private static final SysFileUploadOptions AVATAR_OPTIONS = SysFileUploadOptions.builder()
            .path(AdminConstant.AVATAR_PATH).maxBytes(1024L * 1024).allowedExtension("png").thumbnailSize(72).build();

    private final ISysUserService sysUserService;
    private final ProfileConvert profileConvert;
    private final ISysUserAvatarFacade sysUserAvatarFacade;
    private final SysFileUploader sysFileUploader;
    private final ILoginFacade loginFacade;
    private final AuthenticationManager loginAuthenticationManager;
    private final PasswordEncoder passwordEncoder;
    private final AccountCredentialRevoker accountCredentialRevoker;
    private final ApplicationEventPublisher eventPublisher;

    public ProfileFacade(ISysUserService sysUserService, ProfileConvert profileConvert, ISysUserAvatarFacade sysUserAvatarFacade,
                         SysFileUploader sysFileUploader, ILoginFacade loginFacade,
                         @Qualifier("loginAuthenticationManager") AuthenticationManager loginAuthenticationManager,
                         PasswordEncoder passwordEncoder,
                         AccountCredentialRevoker accountCredentialRevoker,
                         ApplicationEventPublisher eventPublisher) {
        this.sysUserService = sysUserService;
        this.profileConvert = profileConvert;
        this.sysUserAvatarFacade = sysUserAvatarFacade;
        this.sysFileUploader = sysFileUploader;
        this.loginFacade = loginFacade;
        this.loginAuthenticationManager = loginAuthenticationManager;
        this.passwordEncoder = passwordEncoder;
        this.accountCredentialRevoker = accountCredentialRevoker;
        this.eventPublisher = eventPublisher;
    }

    private SysUser currentUser() {
        return sysUserService.getOptById(SecurityUtil.requireLoginUser().getSysUserId())
                .orElseThrow(() -> new BusinessException(ResultCode.UNAUTHENTICATED));
    }

    @Override
    public ProfileDetail doGetDetail() {
        return profileConvert.toProfileDetail(currentUser());
    }

    @Override
    @Transactional
    public R<Void> doUpdate(ProfileUpdateParam param) {
        SysUser sysUser = currentUser();
        if (!sysUserService.updateProfileById(sysUser, param.getSysUserName(),
                param.getSysUserMobile(), param.getSysUserEmail())) {
            return R.fail(ResultCode.VERSION_CONFLICT);
        }
        eventPublisher.publishEvent(new SysUserDisplayChanged(sysUser.getSysUserId()));
        return R.ok();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<ValidationResult> doChangePwd(ProfileChangePwdParam param) {
        LoginUserDetails loginUser = SecurityUtil.requireLoginUser();
        SysUser sysUser = sysUserService.getBySysUserCode(loginUser.getSysUserCode())
                .filter(account -> loginUser.getSysUserId().equals(account.getSysUserId()))
                .orElseThrow(() -> new BusinessException(ResultCode.UNAUTHENTICATED));
        try {
            var authentication = loginAuthenticationManager.authenticate(UsernamePasswordAuthenticationToken
                    .unauthenticated(sysUser.getSysUserCode(), param.getOldPassword()));
            var authenticated = (LoginUserDetails) authentication.getPrincipal();
            if (!sysUser.getSysUserId().equals(authenticated.getSysUserId())) {
                return R.fail(ResultCode.UNAUTHENTICATED);
            }
        } catch (BadCredentialsException failure) {
            if (!loginFacade.recordPasswordFailure(sysUser)) {
                return R.fail(ResultCode.VERSION_CONFLICT);
            }
            // 返回字段错误，避免抛异常回滚失败计数。
            return R.<ValidationResult>fail(ResultCode.INVALID_ARGUMENT).setData(
                    new ValidationResult(List.of(new ValidationError("oldPassword", "原密码不正确"))));
        } catch (AccountStatusException failure) {
            return R.fail(ResultCode.RESOURCE_LOCKED, "账号当前无法修改密码，请稍后再试");
        }
        if (!sysUserService.updatePwdHashById(sysUser, passwordEncoder.encode(param.getNewPassword()))) {
            return R.fail(ResultCode.VERSION_CONFLICT);
        }
        if (sysUser.getLoginFailCount() != null && sysUser.getLoginFailCount() > 0
                && !sysUserService.clearPasswordFailures(sysUser)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        accountCredentialRevoker.revokeAllByUserId(sysUser.getSysUserId());
        return R.ok(null);
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<String> doUploadAvatar(MultipartFile file) {
        byte[] png = AvatarImageProcessor.toPng(file);
        SysUser sysUser = currentUser();
        var result = sysFileUploader.upload(png, "avatar.png", MediaType.IMAGE_PNG_VALUE, AVATAR_OPTIONS);
        if (!sysUserService.updateAvatarById(sysUser, result.getSysFileId())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok(result.getSysFileId());
    }

    @Override
    public void doGetAvatar(HttpServletResponse response) throws IOException {
        sysUserAvatarFacade.doGetAvatar(SecurityUtil.requireLoginUser().getSysUserId(), false, response);
    }

    @Override
    @Transactional
    public R<Void> doResetAvatar() {
        SysUser sysUser = currentUser();
        if (sysUser.getAvatarFileId() != null && !sysUserService.updateAvatarById(sysUser, null)) {
            return R.fail(ResultCode.VERSION_CONFLICT);
        }
        return R.ok();
    }
}
