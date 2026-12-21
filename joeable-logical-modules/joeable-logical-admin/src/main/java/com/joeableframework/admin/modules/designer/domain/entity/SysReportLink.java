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
@TableName("sys_report_link")
public class SysReportLink extends CrudEntity {
    @TableId("sys_report_link_id")
    private String sysReportLinkId;

    @TableField("sys_report_id")
    private String sysReportId;

    @TableField("sys_report_sheet_id")
    private String sysReportSheetId;

    @TableField("link_name")
    private String linkName;

    @TableField("link_type")
    private String linkType;

    @TableField("source_key")
    private String sourceKey;

    @TableField("config_json")
    private String configJson;
}
