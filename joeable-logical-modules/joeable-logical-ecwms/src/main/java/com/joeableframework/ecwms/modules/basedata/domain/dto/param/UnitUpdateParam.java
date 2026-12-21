package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import com.joeableframework.ecwms.common.enums.UnitTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "计量单位修改参数")
public class UnitUpdateParam {

    @NotBlank
    @Size(max = 32)
    @Schema(description = "计量单位主键")
    private String unitId;

    @NotBlank
    @Pattern(regexp = "[A-Za-z0-9]{3}", message = "请输入三位海关代码")
    @Schema(description = "海关计量单位代码")
    private String unitCode;

    @NotBlank
    @Size(max = 50)
    @Schema(description = "单位中文名称")
    private String unitName;

    @Size(max = 100)
    @Schema(description = "单位英文名称")
    private String unitNameEn;

    @Size(max = 30)
    @Schema(description = "单位符号")
    private String unitSymbol;

    @NotNull
    @Schema(description = "单位类型")
    private UnitTypeEnum unitType;

    @Size(max = 32)
    @Schema(description = "基准计量单位主键")
    private String baseUnitId;

    @Positive
    @Digits(integer = 18, fraction = 12)
    @Schema(description = "每单位折合的基准量")
    private BigDecimal conversionRate;

    @NotNull
    @Min(0)
    @Max(6)
    @Schema(description = "数量小数位数")
    private Integer decimalPlaces;

    @Schema(description = "排序号")
    private Integer sortNo;

    @Size(max = 500)
    @Schema(description = "备注")
    private String remark;

    @NotNull
    @PositiveOrZero
    @Schema(description = "乐观锁版本号")
    private Long version;
}
