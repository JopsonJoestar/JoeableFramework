package com.joeableframework.admin.modules.rights.domain.dto.param;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import com.joeableframework.admin.common.constant.AdminConstant;
import com.joeableframework.admin.common.enums.SysResTypeEnum;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import tools.jackson.databind.JsonNode;

import java.util.List;

@Getter
@Setter
@Schema(description = "导入资源节点")
public class SysResImportNode {

    @NotBlank
    @Size(max = 100)
    @Schema(description = "资源名称")
    private String sysResName;

    @NotNull
    @Schema(description = "资源类型")
    private SysResTypeEnum sysResType;

    @Size(max = 100)
    @Pattern(regexp = "(?s).*\\S.*", message = "路由名称不能为空白")
    @Schema(description = "路由名称")
    private String routeName;

    @Size(max = 500)
    @Schema(description = "路由路径")
    private String routePath;

    @Size(max = 500)
    @Schema(description = "页面组件，相对 views 且不含 .vue 后缀")
    private String component;

    @Valid
    @Schema(description = "路由展示设置")
    private SysResRouteMeta routeMeta;

    @Size(max = 100)
    @Pattern(regexp = AdminConstant.PERMISSION_PATTERN, message = "权限码必须采用四段式大驼峰格式")
    @Schema(description = "四段式功能权限码", example = "Admin:Rights:SysUser:Create")
    private String permission;

    @JsonSetter(nulls = Nulls.FAIL)
    @Schema(description = "排序号", defaultValue = "0")
    private Integer sortNo;

    @JsonSetter(nulls = Nulls.FAIL)
    @Schema(description = "是否启用", defaultValue = "true")
    private Boolean enabled;

    @Size(max = 500)
    @Schema(description = "备注")
    private String remark;

    @ArraySchema(schema = @Schema(implementation = SysResImportNode.class))
    private List<JsonNode> children;
}
