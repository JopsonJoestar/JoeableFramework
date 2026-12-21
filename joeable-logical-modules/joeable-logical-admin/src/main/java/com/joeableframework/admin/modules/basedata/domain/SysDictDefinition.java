package com.joeableframework.admin.modules.basedata.domain;

import com.joeableframework.core.enums.IBaseEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Value;

import java.util.Map;

@Value
@Schema(description = "内置字典定义")
public class SysDictDefinition {

    @Schema(description = "字典名称")
    String label;

    @Schema(description = "按枚举声明顺序排列的字典项，键为明细表中的文本编码")
    Map<String, IBaseEnum<?>> items;
}
