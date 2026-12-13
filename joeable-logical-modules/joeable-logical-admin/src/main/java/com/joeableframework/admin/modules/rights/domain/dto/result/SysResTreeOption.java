package com.joeableframework.admin.modules.rights.domain.dto.result;

import com.joeableframework.admin.common.enums.SysResTreeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Value;

@Value
@Schema(description = "资源树选项")
public class SysResTreeOption {

    @Schema(description = "资源树编码")
    SysResTreeEnum code;

    @Schema(description = "资源树显示名称")
    String label;

    @Schema(description = "是否为网页导航资源树")
    Boolean website;
}
