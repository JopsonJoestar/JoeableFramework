package com.joeableframework.admin.modules.system.domain.dto.param;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "系统登录请求")
public class LoginParam {

    @Size(max = 50)
    @Schema(description = "登录账号")
    private String sysUserCode;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Schema(description = "登录密码，UTF-8 编码最多 72 字节", accessMode = Schema.AccessMode.WRITE_ONLY)
    private String sysUserPwd;

    @Size(max = 108)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Schema(description = "确认身份的一次性登录票据", accessMode = Schema.AccessMode.WRITE_ONLY)
    private String loginTicket;

    @Size(max = 32)
    @Schema(description = "选中的权限身份 ID")
    private String sysRightsId;
}
