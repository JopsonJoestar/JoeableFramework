package com.joeableframework.admin.modules.system.domain.session;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Value;

import java.util.Set;

@Value
@Schema(description = "登录身份确认票据")
public class LoginTicket {

    @Schema(description = "用户 ID")
    String sysUserId;

    @Schema(description = "候选权限身份 ID 集合")
    Set<String> sysRightsIds;

    @JsonCreator
    public LoginTicket(@JsonProperty("sysUserId") String sysUserId,
                       @JsonProperty("sysRightsIds") Set<String> sysRightsIds) {
        this.sysUserId = sysUserId;
        this.sysRightsIds = Set.copyOf(sysRightsIds);
    }
}
