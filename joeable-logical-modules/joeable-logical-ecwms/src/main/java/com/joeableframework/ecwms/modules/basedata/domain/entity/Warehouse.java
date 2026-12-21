package com.joeableframework.ecwms.modules.basedata.domain.entity;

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
@TableName(value = "b_warehouse")
@Schema(description = "仓库")
public class Warehouse extends CrudEntity {

    @TableId(value = "warehouse_id")
    @Schema(description = "仓库主键")
    private String warehouseId;

    @TableField(value = "warehouse_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "仓库代码")
    private String warehouseCode;

    @TableField(value = "warehouse_name")
    @Schema(description = "仓库名称")
    private String warehouseName;

    @TableField(value = "record_code")
    @Schema(description = "备案代码")
    private String recordCode;

    @TableField(value = "customs_ems_no")
    @Schema(description = "海关账册号")
    private String customsEmsNo;

    @TableField(value = "sys_org_id")
    @Schema(description = "归属组织主键")
    private String sysOrgId;

    @TableField(value = "sys_org_code")
    @Schema(description = "归属组织编码")
    private String sysOrgCode;

    @TableField(value = "time_zone")
    @Schema(description = "仓库业务时区")
    private String timeZone;

    @TableField(value = "enabled")
    @Schema(description = "是否启用")
    private Boolean enabled;

    @TableField(value = "remark")
    @Schema(description = "备注")
    private String remark;
}
