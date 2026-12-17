package com.joeableframework.admin.modules.rights.domain.dto.result;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Value;

@Value
@Schema(description = "用户展示信息")
public class SysUserDisplay {

    @Schema(description = "用户 ID")
    String sysUserId;

    @Schema(description = "用户代码")
    String sysUserCode;

    @Schema(description = "用户名称")
    String sysUserName;

    @JsonCreator
    public SysUserDisplay(@JsonProperty("sysUserId") String sysUserId,
                          @JsonProperty("sysUserCode") String sysUserCode,
                          @JsonProperty("sysUserName") String sysUserName) {
        this.sysUserId = sysUserId;
        this.sysUserCode = sysUserCode;
        this.sysUserName = sysUserName;
    }
}
