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
@TableName(value = "b_country")
@Schema(description = "国别")
public class Country extends CrudEntity {

    @TableId(value = "country_id")
    @Schema(description = "国别主键")
    private String countryId;

    @TableField(value = "country_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "海关国别代码")
    private String countryCode;

    @TableField(value = "country_name")
    @Schema(description = "国别中文名称")
    private String countryName;

    @TableField(value = "country_name_en")
    @Schema(description = "国别英文名称")
    private String countryNameEn;

    @TableField(value = "iso_alpha2")
    @Schema(description = "ISO两位字母代码")
    private String isoAlpha2;

    @TableField(value = "iso_alpha3")
    @Schema(description = "ISO三位字母代码")
    private String isoAlpha3;

    @TableField(value = "iso_numeric")
    @Schema(description = "ISO三位数字代码")
    private String isoNumeric;

    @TableField(value = "help_code")
    @Schema(description = "助记码")
    private String helpCode;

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
