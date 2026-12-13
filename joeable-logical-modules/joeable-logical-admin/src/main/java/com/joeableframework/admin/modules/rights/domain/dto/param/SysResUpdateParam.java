package com.joeableframework.admin.modules.rights.domain.dto.param;

import com.joeableframework.admin.common.constant.AdminConstant;
import com.joeableframework.admin.common.enums.SysResTreeEnum;
import com.joeableframework.admin.common.enums.SysResTypeEnum;
import com.joeableframework.admin.common.validation.RequiredId;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "修改资源")
public class SysResUpdateParam {

    @RequiredId
    @Schema(description = "资源 ID")
    private String sysResId;

    @NotNull
    @Schema(description = "资源树编码")
    private SysResTreeEnum treeCode;

    @RequiredId
    @Schema(description = "上级资源 ID 或资源树根标识")
    private String parentId;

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

    @NotNull
    @Schema(description = "排序号")
    private Integer sortNo;

    @NotNull
    @Schema(description = "是否启用")
    private Boolean enabled;

    @Size(max = 500)
    @Schema(description = "备注")
    private String remark;
}
