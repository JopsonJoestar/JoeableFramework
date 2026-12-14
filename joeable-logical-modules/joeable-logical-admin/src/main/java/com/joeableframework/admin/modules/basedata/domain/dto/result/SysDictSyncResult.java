package com.joeableframework.admin.modules.basedata.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Value;

import java.util.List;

@Value
@Schema(description = "系统字典同步结果")
public class SysDictSyncResult {

    @Schema(description = "新增字典数")
    Integer createdDicts;

    @Schema(description = "新增明细数")
    Integer createdItems;

    @Schema(description = "已有字典数")
    Integer skippedDicts;

    @Schema(description = "已有明细数")
    Integer skippedItems;

    @Schema(description = "已移除的枚举定义")
    List<String> removed;

    @Schema(description = "冲突原因")
    List<String> conflicts;
}
