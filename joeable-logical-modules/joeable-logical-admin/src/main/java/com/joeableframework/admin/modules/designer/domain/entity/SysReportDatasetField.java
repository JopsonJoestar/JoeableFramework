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
@TableName("sys_report_dataset_field")
public class SysReportDatasetField extends CrudEntity {
    @TableId("sys_report_dataset_field_id")
    private String sysReportDatasetFieldId;

    @TableField("sys_report_dataset_id")
    private String sysReportDatasetId;

    @TableField("field_code")
    private String fieldCode;

    @TableField("field_name")
    private String fieldName;

    @TableField("data_type")
    private String dataType;

    @TableField("format_json")
    private String formatJson;

    @TableField("sort_no")
    private int sortNo;
}
