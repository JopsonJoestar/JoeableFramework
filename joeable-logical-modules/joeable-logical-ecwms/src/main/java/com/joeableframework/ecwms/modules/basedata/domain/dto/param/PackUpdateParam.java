package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Schema(description = "修改包装")
public class PackUpdateParam {

    @Schema(description = "包装主键")
    @NotBlank
    @Size(max = 32)
    private String packId;

    @Schema(description = "乐观锁版本号")
    @NotNull
    private Long version;

    @Schema(description = "包装名称")
    @NotBlank
    @Size(max = 100)
    private String packName;

    @Schema(description = "主单位")
    @NotBlank
    @Size(max = 3)
    private String mainUnit;

    @Schema(description = "每内包装折合主单位数量")
    @Digits(integer = 12, fraction = 6)
    @Positive
    private BigDecimal innerQty;

    @Schema(description = "内包装单位")
    @Size(max = 3)
    private String innerUnit;

    @Schema(description = "每外包装折合主单位数量")
    @Digits(integer = 12, fraction = 6)
    @Positive
    private BigDecimal outerQty;

    @Schema(description = "外包装单位")
    @Size(max = 3)
    private String outerUnit;

    @Schema(description = "每托盘折合主单位数量")
    @Digits(integer = 12, fraction = 6)
    @Positive
    private BigDecimal palletQty;

    @Schema(description = "托盘单位")
    @Size(max = 3)
    private String palletUnit;

    @Schema(description = "备注")
    @Size(max = 500)
    private String remark;
}
