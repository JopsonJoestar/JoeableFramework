package com.joeableframework.ecwms.modules.basedata.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Value;

import java.util.List;
import java.util.Map;

@Value
@Schema(description = "标准字段差异")
public class StandardImportRow {

    @Schema(description = "三位海关代码")
    String code;

    @Schema(description = "默认勾选的常用项")
    Boolean common;

    @Schema(description = "内置字段值，换算关系使用基准代码")
    Map<String, String> standard;

    @Schema(description = "已有资料的对应字段，新增时为空")
    Map<String, String> current;

    @Schema(description = "存在差异的字段名称")
    List<String> changes;

    @Schema(description = "计量含义变更且已有业务引用，无法覆盖")
    Boolean referenced;

    @Schema(description = "依赖的基准单位已停用或不满足同类型基准条件")
    Boolean invalidBase;
}
