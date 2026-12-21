package com.joeableframework.ecwms.modules.basedata.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Value;

@Value
@Schema(description = "业务组织选项")
public class OrgOption {

    @Schema(description = "组织 ID")
    String sysOrgId;

    @Schema(description = "组织编码")
    String sysOrgCode;

    @Schema(description = "组织名称")
    String sysOrgName;

    @Schema(description = "是否启用")
    Boolean enabled;
}
