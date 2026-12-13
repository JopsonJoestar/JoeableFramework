package com.joeableframework.admin.modules.system.domain.session;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Value;

@Value
@Schema(description = "登录会话")
public class LoginSession {

    @Schema(description = "用户 ID")
    String sysUserId;

    @Schema(description = "权限身份 ID")
    String sysRightsId;

    @JsonCreator
    public LoginSession(@JsonProperty("sysUserId") String sysUserId,
                        @JsonProperty("sysRightsId") String sysRightsId) {
        this.sysUserId = sysUserId;
        this.sysRightsId = sysRightsId;
    }
}
