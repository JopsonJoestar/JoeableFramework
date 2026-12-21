package com.joeableframework.ecwms.modules.cost.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Schema(description = "已审核费用明细的独立差额调整")
public class BillAdjustParam {

    @Schema(description = "仓库主键")
    @NotBlank @Size(max = 32)
    private String warehouseId;

    @Schema(description = "费用单主键")
    @NotBlank @Size(max = 32)
    private String costId;

    @Schema(description = "乐观锁版本")
    @NotNull
    private Long version;

    @Schema(description = "业务执行标识")
    @NotBlank @Size(max = 80)
    private String eventKey;

    @Schema(description = "原费用明细")
    @NotBlank @Size(max = 32)
    private String costItemId;

    @Schema(description = "差额，允许负数")
    @NotNull @Digits(integer = 14, fraction = 6)
    private BigDecimal adjustAmount;

    @Schema(description = "调整原因")
    @NotBlank @Size(max = 255)
    private String adjustReason;
}
