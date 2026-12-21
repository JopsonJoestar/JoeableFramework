package com.joeableframework.ecwms.modules.basedata.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Value;

import java.util.List;

@Value
@Schema(description = "内置资料导入结果")
public class StandardImportResult {

    @Schema(description = "新增代码")
    List<String> created;

    @Schema(description = "覆盖代码")
    List<String> updated;

    @Schema(description = "相同或未选择覆盖的代码")
    List<String> skipped;

    @Schema(description = "因引用或基准单位受限而未写入的代码")
    List<String> restricted;
}
