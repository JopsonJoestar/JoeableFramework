package com.joeableframework.admin.modules.rights.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Value;

import java.util.List;

@Value
@Schema(description = "资源导入结果")
public class SysResImportResult {

    @Schema(description = "新增数")
    Integer created;

    @Schema(description = "跳过数")
    Integer skipped;

    @Schema(description = "冲突数")
    Integer conflicts;

    @Schema(description = "资源导入明细")
    List<SysResImportItem> items;
}
