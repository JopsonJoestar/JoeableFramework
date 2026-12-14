package com.joeableframework.admin.modules.basedata.domain.dto.param;

import com.joeableframework.admin.common.validation.RequiredId;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "修改字典")
public class SysDictUpdateParam {

    @RequiredId
    @Schema(description = "字典 ID")
    private String sysDictId;

    @Size(max = 100)
    @Schema(description = "字典编码")
    private String sysDictCode;

    @NotBlank
    @Size(max = 100)
    @Schema(description = "字典名称")
    private String sysDictName;

    @NotNull
    @Schema(description = "排序号")
    private Integer sortNo;

    @Size(max = 500)
    @Schema(description = "备注")
    private String remark;
}
