package com.joeableframework.admin.modules.basedata.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Value;

@Value
@Schema(description = "字典展示选项")
public class SysDictOption {

    @Schema(description = "明细编码")
    String code;

    @Schema(description = "显示名称")
    String label;

    @Schema(description = "标签颜色")
    String color;

    @Schema(description = "是否启用")
    Boolean enabled;
}
