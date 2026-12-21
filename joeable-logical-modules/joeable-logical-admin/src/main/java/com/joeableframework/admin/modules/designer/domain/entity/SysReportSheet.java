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
@TableName("sys_report_sheet")
public class SysReportSheet extends CrudEntity {
    @TableId("sys_report_sheet_id")
    private String sysReportSheetId;

    @TableField("sys_report_id")
    private String sysReportId;

    @TableField("sheet_name")
    private String sheetName;

    @TableField("sort_no")
    private int sortNo;

    @TableField("design_json")
    private String designJson;
}
