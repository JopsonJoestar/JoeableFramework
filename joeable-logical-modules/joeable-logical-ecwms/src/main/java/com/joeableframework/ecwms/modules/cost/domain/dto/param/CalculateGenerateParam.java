package com.joeableframework.ecwms.modules.cost.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Schema(description = "按合同确认生成")
public class CalculateGenerateParam {

    @Schema(description = "仓库主键")
    @NotBlank @Size(max = 32)
    private String warehouseId;

    @Schema(description = "合同费用试算签名")
    @NotEmpty @Size(max = 100)
    private List<@Valid @NotNull CalculateContractParam> contracts;
}
