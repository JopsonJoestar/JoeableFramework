package com.joeableframework.ecwms.modules.basedata.domain.dto.result;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.joeableframework.ecwms.common.enums.UnitTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Getter
@Setter
@Schema(description = "基础资料选项及换算参数")
public class BaseOption {

    @Schema(description = "业务代码或记录 ID")
    private String value;

    @Schema(description = "名称及编码")
    private String label;

    @Schema(description = "允许选择")
    private Boolean enabled;

    @Schema(description = "计量单位主键")
    private String unitId;

    @Schema(description = "海关计量单位代码")
    private String unitCode;

    @Schema(description = "单位符号")
    private String unitSymbol;

    @Schema(description = "单位类型")
    private UnitTypeEnum unitType;

    @Schema(description = "基准计量单位主键")
    private String baseUnitId;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "每单位折合的基准量")
    private BigDecimal conversionRate;

    @Schema(description = "金额小数位数")
    private Integer decimalPlaces;

    @Schema(description = "主单位")
    private String mainUnit;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "每内包装折合主单位数量")
    private BigDecimal innerQty;

    @Schema(description = "内包装单位")
    private String innerUnit;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "每外包装折合主单位数量")
    private BigDecimal outerQty;

    @Schema(description = "外包装单位")
    private String outerUnit;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "每托盘折合主单位数量")
    private BigDecimal palletQty;

    @Schema(description = "托盘单位")
    private String palletUnit;
}
