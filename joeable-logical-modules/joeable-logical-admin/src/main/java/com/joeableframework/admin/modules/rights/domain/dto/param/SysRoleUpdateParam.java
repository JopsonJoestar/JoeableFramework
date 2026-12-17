package com.joeableframework.admin.modules.rights.domain.dto.param;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import com.joeableframework.admin.common.validation.RequiredId;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "修改角色")
public class SysRoleUpdateParam {

    @RequiredId
    @Schema(description = "角色 ID")
    private String sysRoleId;

    @NotBlank
    @Size(max = 100)
    @Schema(description = "角色名称")
    private String sysRoleName;

    @NotNull
    @Schema(description = "排序号")
    private Integer sortNo;

    @Size(max = 500)
    @Schema(description = "备注")
    private String remark;

    @JsonSetter(nulls = Nulls.FAIL)
    @Size(max = 32)
    @Pattern(regexp = "(?s).*\\S.*")
    @Schema(description = "兼容原上级 ID，禁止变更")
    private String parentId;

    // 仅在请求显式携带该字段时触发，避免全局忽略未知属性导致客户端误认为编码已生效。
    @JsonSetter("sysRoleCode")
    private void rejectRoleCode(Object ignored) {
        throw new IllegalArgumentException("角色编码由系统生成，不能指定");
    }
}
