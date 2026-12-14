package com.joeableframework.admin.modules.basedata.domain.dto.param;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "新增字典")
public class SysDictCreateParam {

    @NotBlank
    @Size(max = 100)
    @Schema(description = "字典编码")
    private String sysDictCode;

    @NotBlank
    @Size(max = 100)
    @Schema(description = "字典名称")
    private String sysDictName;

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
