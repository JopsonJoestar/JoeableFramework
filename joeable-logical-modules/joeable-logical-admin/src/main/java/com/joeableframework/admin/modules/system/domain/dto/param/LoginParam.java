package com.joeableframework.admin.modules.system.domain.dto.param;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;

@Getter
@Setter
@Schema(description = "系统登录请求")
public class LoginParam {

    @Size(max = 50)
    @Schema(description = "登录账号")
    private String sysUserCode;

    @Size(max = 72)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Schema(description = "登录密码", accessMode = Schema.AccessMode.WRITE_ONLY)
    private String sysUserPwd;

    @Size(max = 108)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Schema(description = "确认身份的一次性登录票据", accessMode = Schema.AccessMode.WRITE_ONLY)
    private String loginTicket;

    @Size(max = 32)
    @Schema(description = "选中的权限身份 ID")
    private String sysRightsId;

    @JsonIgnore
    @AssertTrue(message = "请提交账号和密码，或提交登录票据和权限身份")
    public boolean isValidLoginRequest() {
        if (loginTicket == null && sysRightsId == null) {
            return StringUtils.hasText(sysUserCode) && StringUtils.hasText(sysUserPwd)
                    && sysUserPwd.length() <= 72 && sysUserPwd.getBytes(StandardCharsets.UTF_8).length <= 72;
        }
        return sysUserCode == null && sysUserPwd == null
                && StringUtils.hasText(loginTicket) && StringUtils.hasText(sysRightsId);
    }
}
