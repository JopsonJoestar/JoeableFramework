package com.joeableframework.admin.modules.basedata.domain.dto.param;

import com.joeableframework.admin.common.validation.DictColor;
import com.joeableframework.admin.common.validation.RequiredId;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "修改字典明细")
public class SysDictItemUpdateParam {

    @RequiredId
    @Schema(description = "字典明细 ID")
    private String sysDictItemId;

    @NotBlank
    @Size(max = 100)
    @Schema(description = "字典明细编码")
    private String sysDictItemCode;

    @NotBlank
    @Size(max = 100)
    @Schema(description = "字典明细名称")
    private String sysDictItemName;

    @DictColor
    @Schema(description = "标签颜色，内置颜色编码或 #RRGGBB，空值使用默认色")
    private String color;

    @NotNull
    @Schema(description = "排序号")
    private Integer sortNo;

    @Size(max = 500)
    @Schema(description = "备注")
    private String remark;
}
