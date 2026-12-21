package com.joeableframework.ecwms.modules.basedata.domain.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.ecwms.common.enums.VehicleTypeEnum;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@TableName(value = "b_vehicle")
@Schema(description = "车辆")
public class Vehicle extends CrudEntity {

    @TableId(value = "vehicle_id")
    @Schema(description = "车辆主键")
    private String vehicleId;

    @TableField(value = "company_name")
    @Schema(description = "公司名称")
    private String companyName;

    @TableField(value = "vehicle_no")
    @Schema(description = "车牌号")
    private String vehicleNo;

    @TableField(value = "vehicle_type")
    @Schema(description = "车辆类型代码")
    private VehicleTypeEnum vehicleType;

    @TableField(value = "driver_name")
    @Schema(description = "司机姓名")
    private String driverName;

    @TableField(value = "driver_id_card")
    @Schema(description = "司机身份证号")
    private String driverIdCard;

    @TableField(value = "driver_phone")
    @Schema(description = "司机电话")
    private String driverPhone;

    @TableField(value = "vehicle_weight")
    @Schema(description = "车辆重量")
    private BigDecimal vehicleWeight;

    @TableField(value = "weight_unit")
    @Schema(description = "重量单位代码")
    private String weightUnit;

    @TableField(value = "enabled")
    @Schema(description = "是否启用")
    private Boolean enabled;

    @TableField(value = "remark")
    @Schema(description = "备注")
    private String remark;
}
