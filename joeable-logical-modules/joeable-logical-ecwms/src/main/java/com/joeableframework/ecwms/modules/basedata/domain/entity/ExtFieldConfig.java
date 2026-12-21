package com.joeableframework.ecwms.modules.basedata.domain.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.ecwms.common.enums.DataTypeEnum;
import com.joeableframework.ecwms.common.enums.ExtControlEnum;
import com.joeableframework.ecwms.common.enums.ExtScopeEnum;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName(value = "b_ext_field_config")
@Schema(description = "扩展字段配置")
public class ExtFieldConfig extends CrudEntity {

    @TableId(value = "ext_field_config_id")
    @Schema(description = "扩展字段配置主键")
    private String extFieldConfigId;

    @TableField(value = "entruster_id")
    @Schema(description = "委托人主键")
    private String entrusterId;

    @TableField(value = "ext_scope")
    @Schema(description = "扩展字段作用域（商品 PRODUCT、入库 INBOUND、出库 OUTBOUND、明细 ITEM、装车 LOAD）")
    private ExtScopeEnum extScope;

    @TableField(value = "field_name")
    @Schema(description = "扩展属性键")
    private String fieldName;

    @TableField(value = "display_name")
    @Schema(description = "显示名称")
    private String displayName;

    @TableField(value = "data_type")
    @Schema(description = "数据类型")
    private DataTypeEnum dataType;

    @TableField(value = "control_type")
    @Schema(description = "控件类型")
    private ExtControlEnum controlType;

    @TableField(value = "required")
    @Schema(description = "是否必填")
    private Boolean required;

    @TableField(value = "form_visible")
    @Schema(description = "表单是否显示")
    private Boolean formVisible;

    @TableField(value = "detail_visible")
    @Schema(description = "详情是否显示")
    private Boolean detailVisible;

    @TableField(value = "query_visible")
    @Schema(description = "查询是否显示")
    private Boolean queryVisible;

    @TableField(value = "list_visible")
    @Schema(description = "列表是否显示")
    private Boolean listVisible;

    @TableField(value = "options_json")
    @Schema(description = "下拉或单选选项")
    private String optionsJson;

    @TableField(value = "locked")
    @Schema(description = "关键属性是否锁定")
    private Boolean locked;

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
