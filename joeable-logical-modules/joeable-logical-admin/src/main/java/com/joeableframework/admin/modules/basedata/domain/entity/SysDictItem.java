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
@TableName(value = "sys_dict_item")
@Schema(description = "字典明细")
public class SysDictItem extends CrudEntity {

    @TableId(value = "sys_dict_item_id")
    @Schema(description = "字典明细 ID")
    private String sysDictItemId;

    @TableField(value = "sys_dict_id", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "字典 ID")
    private String sysDictId;

    @TableField(value = "sys_dict_item_code")
    @Schema(description = "字典明细编码")
    private String sysDictItemCode;

    @TableField(value = "sys_dict_item_name")
    @Schema(description = "字典明细名称")
    private String sysDictItemName;

    @TableField(value = "color")
    @Schema(description = "标签颜色")
    private String color;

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
