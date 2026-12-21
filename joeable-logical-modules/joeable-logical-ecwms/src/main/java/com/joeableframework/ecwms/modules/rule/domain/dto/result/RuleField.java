package com.joeableframework.ecwms.modules.rule.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Value;

import java.util.List;

@Value
@Schema(description = "目录字段")
public class RuleField {

    @Schema(description = "参数键")
    String key;

    @Schema(description = "控件")
    String control;

    @Schema(description = "可选范围")
    List<String> options;

    @Schema(description = "初始值")
    Object initial;

    @Schema(description = "是否必填")
    Boolean required;
}
