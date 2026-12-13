package com.joeableframework.admin.modules.rights.domain.dto.result;

import com.joeableframework.admin.common.enums.SysResImportActionEnum;
import com.joeableframework.admin.common.enums.SysResTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Value;

@Value
@Schema(description = "资源导入明细")
public class SysResImportItem {

    @Schema(description = "资源路径")
    String path;

    @Schema(description = "资源类型")
    SysResTypeEnum sysResType;

    @Schema(description = "处理方式")
    SysResImportActionEnum action;

    @Schema(description = "冲突原因或字段差异")
    String message;
}
