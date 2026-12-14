package com.joeableframework.admin.modules.basedata.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "字典明细列表")
public class SysDictItemRow {

    @Schema(description = "字典明细 ID")
    private String sysDictItemId;

    @Schema(description = "字典 ID")
    private String sysDictId;

    @Schema(description = "字典明细编码")
    private String sysDictItemCode;

    @Schema(description = "字典明细名称")
    private String sysDictItemName;

    @Schema(description = "标签颜色")
    private String color;

    @Schema(description = "排序号")
    private Integer sortNo;

    @Schema(description = "是否启用")
    private Boolean enabled;

    @Schema(description = "备注")
    private String remark;
}
