package com.joeableframework.admin.modules.basedata.domain.dto.param;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import com.joeableframework.admin.common.constant.AdminConstant;
import com.joeableframework.admin.common.validation.RequiredId;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "新增字典明细")
public class SysDictItemCreateParam {

    @RequiredId
    @Schema(description = "字典 ID")
    private String sysDictId;

    @NotBlank
    @Size(max = 100)
    @Schema(description = "字典明细编码")
    private String sysDictItemCode;

    @NotBlank
    @Size(max = 100)
    @Schema(description = "字典明细名称")
    private String sysDictItemName;

    @Pattern(regexp = AdminConstant.DICT_COLOR_PATTERN)
    @Schema(description = "标签颜色")
    private String color;

    @JsonSetter(nulls = Nulls.FAIL)
    @Schema(description = "排序号", defaultValue = "0")
    private Integer sortNo;

    @JsonSetter(nulls = Nulls.FAIL)
    @Schema(description = "是否启用", defaultValue = "true")
    private Boolean enabled;

    @Size(max = 500)
    @Schema(description = "备注")
    private String remark;
}
