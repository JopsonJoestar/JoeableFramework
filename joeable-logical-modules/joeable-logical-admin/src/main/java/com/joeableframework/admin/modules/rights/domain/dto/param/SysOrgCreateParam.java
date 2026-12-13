package com.joeableframework.admin.modules.rights.domain.dto.param;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import com.joeableframework.admin.common.enums.SysOrgTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "新增组织")
public class SysOrgCreateParam {

    @Size(max = 32)
    @Pattern(regexp = "(?s).*\\S.*")
    @Schema(description = "上级 ID")
    private String parentId;

    @NotNull
    @Schema(description = "组织类型")
    private SysOrgTypeEnum sysOrgType;

    @JsonSetter(nulls = Nulls.FAIL)
    @Schema(description = "是否启用", defaultValue = "true")
    private Boolean enabled;

    @NotBlank
    @Size(max = 100)
    @Schema(description = "组织名称")
    private String sysOrgName;

    @JsonSetter(nulls = Nulls.FAIL)
    @Schema(description = "排序号", defaultValue = "0")
    private Integer sortNo;

    @Size(max = 500)
    @Schema(description = "备注")
    private String remark;
}
