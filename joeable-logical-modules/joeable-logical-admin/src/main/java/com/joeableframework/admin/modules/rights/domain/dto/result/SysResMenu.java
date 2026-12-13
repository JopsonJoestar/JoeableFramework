package com.joeableframework.admin.modules.rights.domain.dto.result;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonRawValue;
import com.joeableframework.admin.common.enums.SysResTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Schema(description = "网页菜单或目录")
public class SysResMenu {

    @Schema(description = "资源 ID")
    private String sysResId;

    @JsonIgnore
    @Schema(description = "组树用父资源 ID")
    private String parentId;

    @Schema(description = "资源名称")
    private String sysResName;

    @Schema(description = "资源类型，FOLDER 或 MENU")
    private SysResTypeEnum sysResType;

    @Schema(description = "路由名称")
    private String routeName;

    @Schema(description = "路由路径")
    private String routePath;

    @Schema(description = "页面组件")
    private String component;

    @JsonRawValue
    @Schema(description = "路由展示配置，来自数据库 JSON 列", type = "object")
    private String routeMeta;

    @Schema(description = "下级目录和菜单")
    private List<SysResMenu> children;
}
