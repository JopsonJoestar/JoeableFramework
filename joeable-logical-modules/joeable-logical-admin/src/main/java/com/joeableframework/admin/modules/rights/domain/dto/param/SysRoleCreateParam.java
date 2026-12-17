package com.joeableframework.admin.modules.rights.domain.dto.param;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import com.joeableframework.admin.common.validation.RequiredId;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "新增角色")
public class SysRoleCreateParam {

    @JsonSetter(nulls = Nulls.FAIL)
    @Schema(description = "是否启用", defaultValue = "true")
    private Boolean enabled;

    @NotBlank
    @Size(max = 100)
    @Schema(description = "角色名称")
    private String sysRoleName;

    @JsonSetter(nulls = Nulls.FAIL)
    @Schema(description = "排序号", defaultValue = "0")
    private Integer sortNo;

    @Size(max = 500)
    @Schema(description = "备注")
    private String remark;

    @RequiredId
    @Schema(description = "上级 ID")
    private String parentId;

    // 仅在请求显式携带该字段时触发，避免全局忽略未知属性导致客户端误认为编码已生效。
    @JsonSetter("sysRoleCode")
    private void rejectRoleCode(Object ignored) {
        throw new IllegalArgumentException("角色编码由系统生成，不能指定");
    }
}
