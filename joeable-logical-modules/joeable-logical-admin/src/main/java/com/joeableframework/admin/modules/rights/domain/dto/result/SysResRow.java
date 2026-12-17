package com.joeableframework.admin.modules.rights.domain.dto.result;

import com.joeableframework.admin.common.enums.SysResTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "资源及父级链节点")
public class SysResRow {

    @Schema(description = "资源 ID")
    private String sysResId;

    @Schema(description = "所属应用主键")
    private String sysAppId;

    @Schema(description = "上级资源 ID 或根标识")
    private String parentId;

    @Schema(description = "资源名称")
    private String sysResName;

    @Schema(description = "资源类型")
    private SysResTypeEnum sysResType;

    @Schema(description = "排序号")
    private Integer sortNo;

    @Schema(description = "路由名称")
    private String routeName;

    @Schema(description = "路由路径")
    private String routePath;

    @Schema(description = "功能权限码")
    private String permission;

    @Schema(description = "本节点是否启用")
    private Boolean enabled;
}
