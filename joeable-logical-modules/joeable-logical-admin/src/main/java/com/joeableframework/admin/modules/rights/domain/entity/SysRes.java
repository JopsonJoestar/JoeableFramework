package com.joeableframework.admin.modules.rights.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.admin.common.enums.SysResTypeEnum;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName(value = "sys_res")
@Schema(description = "系统资源")
public class SysRes extends CrudEntity {

    @TableId(value = "sys_res_id")
    @Schema(description = "资源 ID")
    private String sysResId;

    @TableField(value = "sys_app_id", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "所属应用主键")
    private String sysAppId;

    @TableField(value = "parent_id")
    @Schema(description = "父资源 ID 或资源树根标识")
    private String parentId;

    @TableField(value = "sys_res_name")
    @Schema(description = "资源名称")
    private String sysResName;

    @TableField(value = "sys_res_type", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "资源类型")
    private SysResTypeEnum sysResType;

    @TableField(value = "route_name")
    @Schema(description = "路由名称")
    private String routeName;

    @TableField(value = "route_path")
    @Schema(description = "路由路径")
    private String routePath;

    @TableField(value = "component")
    @Schema(description = "页面组件")
    private String component;

    @TableField(value = "route_meta")
    @Schema(description = "路由元数据")
    private String routeMeta;

    @TableField(value = "permission")
    @Schema(description = "功能权限码")
    private String permission;

    @TableField(value = "sort_no")
    @Schema(description = "排序号")
    private Integer sortNo;

    @TableField(value = "enabled")
    @Schema(description = "是否启用")
    private Boolean enabled;

    @TableField(value = "remark")
    @Schema(description = "备注")
    private String remark;
}
