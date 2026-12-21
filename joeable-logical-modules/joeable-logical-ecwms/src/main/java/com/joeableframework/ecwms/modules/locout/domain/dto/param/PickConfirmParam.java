package com.joeableframework.ecwms.modules.locout.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@Schema(description = "单拣或波次合拣")
public class PickConfirmParam {

    @Schema(description = "仓库主键")
    @NotBlank @Size(max = 32)
    private String warehouseId;

    @Schema(description = "业务执行键")
    @NotBlank @Size(max = 64)
    private String eventKey;

    @Schema(description = "作业单主键")
    private String locoutJobId;

    @Schema(description = "波次主键")
    private String locoutJobWaveId;

    @Schema(description = "实扫来源库位")
    @NotBlank @Size(max = 100)
    private String sourceBin;

    @Schema(description = "实扫条码")
    @NotBlank @Size(max = 100)
    private String barcode;

    @Schema(description = "实扫复核库位")
    @NotBlank @Size(max = 100)
    private String targetBin;

    @Schema(description = "目标托盘，空值为散放")
    @Size(max = 100)
    private String targetPalletNo;

    @Schema(description = "本次主数量")
    @NotNull @Positive @Digits(integer = 12, fraction = 6)
    private BigDecimal qty;

    @Schema(description = "选中的明细及版本")
    @NotEmpty
    private List<@NotNull @Valid ExecutionLineParam> items;
}
