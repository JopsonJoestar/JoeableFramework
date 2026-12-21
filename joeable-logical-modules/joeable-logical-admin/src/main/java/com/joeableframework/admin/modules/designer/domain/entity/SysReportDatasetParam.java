package com.joeableframework.admin.modules.designer.domain.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = true)
@TableName("sys_report_dataset_param")
public class SysReportDatasetParam extends CrudEntity {
    @TableId("sys_report_dataset_param_id")
    private String sysReportDatasetParamId;

    @TableField("sys_report_dataset_id")
    private String sysReportDatasetId;

    @TableField("param_code")
    private String paramCode;

    @TableField("param_name")
    private String paramName;

    @TableField("data_type")
    private String dataType;

    @TableField("default_value")
    private String defaultValue;

    @TableField("required")
    private boolean required;

    @TableField("query_visible")
    private boolean queryVisible;

    @TableField("control_type")
    private String controlType;

    @TableField("control_json")
    private String controlJson;

    @TableField("sort_no")
    private int sortNo;
}
