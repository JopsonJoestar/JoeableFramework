package com.joeableframework.ecwms.modules.basedata.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.ecwms.common.enums.UnitTypeEnum;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@TableName(value = "b_unit")
@Schema(description = "计量单位")
public class Unit extends CrudEntity {

    @TableId(value = "unit_id")
    @Schema(description = "计量单位主键")
    private String unitId;

    @TableField(value = "unit_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "海关计量单位代码")
    private String unitCode;

    @TableField(value = "unit_name")
    @Schema(description = "单位中文名称")
    private String unitName;

    @TableField(value = "unit_name_en")
    @Schema(description = "单位英文名称")
    private String unitNameEn;

    @TableField(value = "unit_symbol")
    @Schema(description = "单位符号")
    private String unitSymbol;

    @TableField(value = "unit_type")
    @Schema(description = "单位类型")
    private UnitTypeEnum unitType;

    @TableField(value = "base_unit_id")
    @Schema(description = "基准计量单位主键")
    private String baseUnitId;

    @TableField(value = "conversion_rate")
    @Schema(description = "每单位折合的基准量")
    private BigDecimal conversionRate;

    @TableField(value = "decimal_places")
    @Schema(description = "数量小数位数")
    private Integer decimalPlaces;

    @TableField(value = "sort_no")
    @Schema(description = "排序号")
    private Integer sortNo;

    @TableField(value = "enabled")
    @Schema(description = "是否启用")
    private Boolean enabled;

    @TableField(value = "remark")
    @Schema(description = "备注")
    private String remark;
}
