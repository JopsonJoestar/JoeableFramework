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
@TableName("sys_report_dataset")
public class SysReportDataset extends CrudEntity {
    @TableId("sys_report_dataset_id")
    private String sysReportDatasetId;

    @TableField("sys_report_id")
    private String sysReportId;

    @TableField("dataset_code")
    private String datasetCode;

    @TableField("dataset_name")
    private String datasetName;

    @TableField("provider_code")
    private String providerCode;

    @TableField("config_json")
    private String configJson;

    @TableField("sort_no")
    private int sortNo;
}
