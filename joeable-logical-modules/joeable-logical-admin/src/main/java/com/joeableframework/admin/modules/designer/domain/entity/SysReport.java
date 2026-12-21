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
@TableName("sys_report")
public class SysReport extends CrudEntity {
    @TableId("sys_report_id")
    private String sysReportId;

    @TableField("report_code")
    private String reportCode;

    @TableField("report_name")
    private String reportName;

    @TableField("report_desc")
    private String reportDesc;

    @TableField("thumbnail_file_id")
    private String thumbnailFileId;

    @TableField("disabled")
    private boolean disabled;

    @TableField("schema_version")
    private int schemaVersion;
}
