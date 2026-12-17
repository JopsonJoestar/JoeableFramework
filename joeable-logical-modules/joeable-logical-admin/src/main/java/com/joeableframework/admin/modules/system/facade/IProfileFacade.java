package com.joeableframework.admin.modules.system.facade;

import com.joeableframework.admin.modules.system.domain.dto.param.ProfileChangePwdParam;
import com.joeableframework.admin.modules.system.domain.dto.param.ProfileUpdateParam;
import com.joeableframework.admin.modules.system.domain.dto.result.ProfileDetail;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ValidationResult;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface IProfileFacade {

    ProfileDetail doGetDetail();

    R<Void> doUpdate(ProfileUpdateParam param);

    R<ValidationResult> doChangePwd(ProfileChangePwdParam param);

    R<String> doUploadAvatar(MultipartFile file);

    void doGetAvatar(HttpServletResponse response) throws IOException;

    R<Void> doResetAvatar();
}
