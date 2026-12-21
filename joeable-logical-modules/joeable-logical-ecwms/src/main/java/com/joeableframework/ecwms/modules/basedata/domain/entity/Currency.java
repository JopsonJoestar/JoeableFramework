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
@TableName(value = "b_currency")
@Schema(description = "币别")
public class Currency extends CrudEntity {

    @TableId(value = "currency_id")
    @Schema(description = "币别主键")
    private String currencyId;

    @TableField(value = "currency_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "海关币别代码")
    private String currencyCode;

    @TableField(value = "currency_name")
    @Schema(description = "币别中文名称")
    private String currencyName;

    @TableField(value = "currency_name_en")
    @Schema(description = "币别英文名称")
    private String currencyNameEn;

    @TableField(value = "iso_code")
    @Schema(description = "ISO三位字母代码")
    private String isoCode;

    @TableField(value = "iso_numeric")
    @Schema(description = "ISO三位数字代码")
    private String isoNumeric;

    @TableField(value = "currency_symbol")
    @Schema(description = "货币符号")
    private String currencySymbol;

    @TableField(value = "decimal_places")
    @Schema(description = "金额小数位数")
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
