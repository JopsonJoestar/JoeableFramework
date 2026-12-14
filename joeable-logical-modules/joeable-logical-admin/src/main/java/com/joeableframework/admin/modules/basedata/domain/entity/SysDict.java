package com.joeableframework.admin.modules.basedata.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName(value = "sys_dict")
@Schema(description = "字典")
public class SysDict extends CrudEntity {

    @TableId(value = "sys_dict_id")
    @Schema(description = "字典 ID")
    private String sysDictId;

    @TableField(value = "sys_dict_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "字典编码")
    private String sysDictCode;

    @TableField(value = "sys_dict_name")
    @Schema(description = "字典名称")
    private String sysDictName;

    @TableField(value = "fixed", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "是否固定")
    private Boolean fixed;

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
