package com.joeableframework.ecwms.modules.locout.domain.dto.param;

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
@Schema(description = "打包复核")
public class ReviewConfirmParam {

    @Schema(description = "仓库主键")
    @NotBlank @Size(max = 32)
    private String warehouseId;

    @Schema(description = "业务执行键")
    @NotBlank @Size(max = 64)
    private String eventKey;

    @Schema(description = "作业单主键")
    @NotBlank @Size(max = 32)
    private String locoutJobId;

    @Schema(description = "拣货记录主键")
    @NotBlank @Size(max = 32)
    private String locoutJobPickItemId;

    @Schema(description = "实扫条码")
    @NotBlank @Size(max = 100)
    private String barcode;

    @Schema(description = "本次主数量")
    @NotNull @Positive @Digits(integer = 12, fraction = 6)
    private BigDecimal qty;

    @Schema(description = "版本号")
    @NotNull
    private Long version;
}
