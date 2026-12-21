package com.joeableframework.ecwms.modules.basedata.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.ecwms.common.enums.WareZoneModeEnum;
import com.joeableframework.ecwms.common.enums.WareZoneTypeEnum;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName(value = "b_ware_zone")
@Schema(description = "库区")
public class WareZone extends CrudEntity {

    @TableId(value = "ware_zone_id")
    @Schema(description = "库区主键")
    private String wareZoneId;

    @TableField(value = "warehouse_id")
    @Schema(description = "仓库主键")
    private String warehouseId;

    @TableField(value = "ware_zone_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "库区代码")
    private String wareZoneCode;

    @TableField(value = "ware_zone_name")
    @Schema(description = "库区名称")
    private String wareZoneName;

    @TableField(value = "ware_zone_mode")
    @Schema(description = "库区属性代码")
    private WareZoneModeEnum wareZoneMode;

    @TableField(value = "ware_zone_type")
    @Schema(description = "库区类型代码")
    private WareZoneTypeEnum wareZoneType;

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
