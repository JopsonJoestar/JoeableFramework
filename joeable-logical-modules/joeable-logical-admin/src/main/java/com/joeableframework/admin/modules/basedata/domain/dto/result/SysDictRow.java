package com.joeableframework.admin.modules.basedata.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "字典列表")
public class SysDictRow {

    @Schema(description = "字典 ID")
    private String sysDictId;

    @Schema(description = "字典编码")
    private String sysDictCode;

    @Schema(description = "字典名称")
    private String sysDictName;

    @Schema(description = "是否内置")
    private Boolean fixed;

    @Schema(description = "排序号")
    private Integer sortNo;

    @Schema(description = "是否启用")
    private Boolean enabled;

    @Schema(description = "备注")
    private String remark;
}
