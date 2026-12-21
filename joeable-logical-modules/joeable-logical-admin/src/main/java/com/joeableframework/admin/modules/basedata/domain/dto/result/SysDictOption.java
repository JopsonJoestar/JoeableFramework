package com.joeableframework.admin.modules.basedata.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Value;

@Value
@Schema(description = "字典展示选项")
public class SysDictOption {

    @Schema(description = "内置选项使用枚举编码类型，自定义选项使用字符串", oneOf = {String.class, Integer.class})
    Object code;

    @Schema(description = "显示名称")
    String label;

    @Schema(description = "标签颜色")
    String color;

    @Schema(description = "是否启用")
    Boolean enabled;
}
