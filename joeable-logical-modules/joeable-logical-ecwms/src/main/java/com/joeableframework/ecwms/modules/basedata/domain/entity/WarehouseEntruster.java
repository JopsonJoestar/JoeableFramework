package com.joeableframework.ecwms.modules.basedata.domain.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName(value = "b_warehouse_entruster")
@Schema(description = "仓库委托人关系")
public class WarehouseEntruster extends CrudEntity {

    @TableId(value = "warehouse_entruster_id")
    @Schema(description = "仓库委托人关系主键")
    private String warehouseEntrusterId;

    @TableField(value = "warehouse_id")
    @Schema(description = "仓库主键")
    private String warehouseId;

    @TableField(value = "entruster_id")
    @Schema(description = "委托人主键")
    private String entrusterId;

    @TableField(value = "sys_org_code")
    @Schema(description = "归属组织编码")
    private String sysOrgCode;

    @TableField(value = "enabled")
    @Schema(description = "是否启用")
    private Boolean enabled;

    @TableField(value = "remark")
    @Schema(description = "备注")
    private String remark;
}
