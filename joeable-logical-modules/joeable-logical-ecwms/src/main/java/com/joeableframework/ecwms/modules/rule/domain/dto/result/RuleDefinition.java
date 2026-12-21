package com.joeableframework.ecwms.modules.rule.domain.dto.result;

import com.joeableframework.ecwms.common.enums.RuleCodeEnum;
import com.joeableframework.ecwms.modules.rule.catalog.RulePhase;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Value;

import java.util.List;

@Value
@Schema(description = "规则目录项目")
public class RuleDefinition {

    @Schema(description = "项目代码")
    RuleCodeEnum ruleCode;

    @Schema(description = "名称")
    String label;

    @Schema(description = "说明")
    String description;

    @Schema(description = "处理阶段")
    RulePhase phase;

    @Schema(description = "参数")
    List<RuleField> fields;

    @Schema(description = "互斥项目")
    List<RuleCodeEnum> excludes;
}
