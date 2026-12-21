package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "币别修改参数")
public class CurrencyUpdateParam {

    @NotBlank
    @Size(max = 32)
    @Schema(description = "币别主键")
    private String currencyId;

    @NotBlank
    @Pattern(regexp = "[A-Za-z0-9]{3}", message = "请输入三位海关代码")
    @Schema(description = "海关币别代码")
    private String currencyCode;

    @NotBlank
    @Size(max = 50)
    @Schema(description = "币别中文名称")
    private String currencyName;

    @Size(max = 100)
    @Schema(description = "币别英文名称")
    private String currencyNameEn;

    @Pattern(regexp = "[A-Z]{3}", message = "ISO 编码格式不正确")
    @Schema(description = "ISO三位字母代码")
    private String isoCode;

    @Pattern(regexp = "[0-9]{3}", message = "ISO 编码格式不正确")
    @Schema(description = "ISO三位数字代码")
    private String isoNumeric;

    @Size(max = 20)
    @Schema(description = "货币符号")
    private String currencySymbol;

    @NotNull
    @Min(0)
    @Max(6)
    @Schema(description = "金额小数位数")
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
