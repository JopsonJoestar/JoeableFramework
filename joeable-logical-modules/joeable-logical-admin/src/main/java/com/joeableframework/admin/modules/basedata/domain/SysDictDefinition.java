package com.joeableframework.admin.modules.basedata.domain;

import com.joeableframework.core.enums.IBaseEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Value;

import java.util.List;

@Value
@Schema(description = "内置字典定义")
public class SysDictDefinition {

    @Schema(description = "字典名称")
    String label;

    @Schema(description = "枚举声明顺序中的字典项")
    List<IBaseEnum> items;
}
