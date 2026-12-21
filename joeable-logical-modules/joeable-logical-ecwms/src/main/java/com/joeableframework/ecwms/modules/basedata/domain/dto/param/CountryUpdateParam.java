package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "国别修改参数")
public class CountryUpdateParam {

    @NotBlank
    @Size(max = 32)
    @Schema(description = "国别主键")
    private String countryId;

    @NotBlank
    @Pattern(regexp = "[A-Za-z0-9]{3}", message = "请输入三位海关代码")
    @Schema(description = "海关国别代码")
    private String countryCode;

    @NotBlank
    @Size(max = 100)
    @Schema(description = "国别中文名称")
    private String countryName;

    @Size(max = 200)
    @Schema(description = "国别英文名称")
    private String countryNameEn;

    @Pattern(regexp = "[A-Z]{2}", message = "ISO 编码格式不正确")
    @Schema(description = "ISO两位字母代码")
    private String isoAlpha2;

    @Pattern(regexp = "[A-Z]{3}", message = "ISO 编码格式不正确")
    @Schema(description = "ISO三位字母代码")
    private String isoAlpha3;

    @Pattern(regexp = "[0-9]{3}", message = "ISO 编码格式不正确")
    @Schema(description = "ISO三位数字代码")
    private String isoNumeric;

    @Size(max = 100)
    @Schema(description = "助记码")
    private String helpCode;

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
